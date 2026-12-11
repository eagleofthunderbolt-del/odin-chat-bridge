package org.odin.chatbridge.signal

import java.util.Locale

enum class SignalCategory { ACTION, DECISION, DEADLINE, CHANGE, RISK, REFERENCE, NOISE, UNCERTAIN }

data class SignalEvidence(
    val sourceId: String,
    val capturedAtEpochMs: Long,
    val originalText: String,
    val startOffset: Int,
    val endOffset: Int
)

data class SignalCandidate(
    val id: String,
    val category: SignalCategory,
    val summary: String,
    val evidence: SignalEvidence,
    val relevance: Int,
    val novelty: Int,
    val urgency: Int,
    val freshness: Int,
    val confidence: Double,
    val duplicateCount: Int = 1,
    val explanation: String,
    val pinned: Boolean = false,
    val dismissed: Boolean = false
) {
    val score: Int
        get() = relevance + novelty + urgency + freshness - ((duplicateCount - 1) * 5)
}

data class SignalAnalysis(val items: List<SignalCandidate>, val sourceId: String, val capturedAtEpochMs: Long)

/** Deterministic on-device first-pass classifier for content explicitly supplied by the user. */
class SignalNoiseEngine {
    fun analyze(
        text: String,
        sourceId: String,
        capturedAtEpochMs: Long,
        pinnedTerms: Set<String> = emptySet()
    ): SignalAnalysis {
        if (text.isBlank()) return SignalAnalysis(emptyList(), sourceId, capturedAtEpochMs)
        val candidates = splitWithOffsets(text).mapNotNull { (start, end, raw) ->
            val leadingTrim = raw.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            val original = raw.trim()
            if (original.isEmpty()) return@mapNotNull null
            val actualStart = start + leadingTrim
            val normalized = normalize(original)
            val category = classify(normalized, original.endsWith('?'))
            val confidence = confidenceFor(category, normalized)
            // A pinned keyword must not turn obvious boilerplate into a surfaced signal.
            val pinned = category != SignalCategory.NOISE &&
                pinnedTerms.map(::normalize).any { it.isNotBlank() && normalized.contains(it) }
            val relevance = (when (category) {
                SignalCategory.ACTION, SignalCategory.DECISION, SignalCategory.DEADLINE,
                SignalCategory.CHANGE, SignalCategory.RISK -> 5
                SignalCategory.REFERENCE -> 3
                SignalCategory.UNCERTAIN -> 2
                SignalCategory.NOISE -> 0
            }) + if (pinned) 4 else 0
            val urgency = when {
                category == SignalCategory.DEADLINE && containsAny(normalized, listOf("urgent", "asap", "today", "tomorrow")) -> 5
                category == SignalCategory.DEADLINE -> 4
                category == SignalCategory.RISK && containsAny(normalized, listOf("urgent", "asap")) -> 4
                category == SignalCategory.RISK -> 3
                else -> 0
            }
            val summary = original.replace(Regex("\\s+"), " ").take(180)
            SignalCandidate(
                id = "${sourceId}:${actualStart}:${end}",
                category = category,
                summary = summary,
                evidence = SignalEvidence(sourceId, capturedAtEpochMs, original, actualStart, end),
                relevance = relevance,
                novelty = if (category == SignalCategory.NOISE) 0 else 2,
                urgency = urgency,
                freshness = 3,
                confidence = confidence,
                explanation = when {
                    pinned -> "Matches a user-pinned topic"
                    category == SignalCategory.NOISE -> "Likely incidental or low-value text"
                    confidence < 0.6 -> "Classification is uncertain; review the original"
                    category == SignalCategory.DEADLINE -> "Time-sensitive obligation detected"
                    category == SignalCategory.ACTION -> "Explicit next step detected"
                    category == SignalCategory.DECISION -> "Decision or agreed constraint detected"
                    category == SignalCategory.RISK -> "Potential blocker or risk detected"
                    else -> "Potentially useful information"
                }
            )
        }

        val grouped = LinkedHashMap<String, SignalCandidate>()
        for (candidate in candidates) {
            val key = normalize(candidate.evidence.originalText)
            val previous = grouped[key]
            grouped[key] = if (previous == null) candidate else previous.copy(
                duplicateCount = previous.duplicateCount + 1,
                explanation = "Repeated ${previous.duplicateCount + 1} times; original evidence retained"
            )
        }
        return SignalAnalysis(
            items = grouped.values.sortedWith(
                compareByDescending<SignalCandidate> { it.score }
                    .thenByDescending { it.confidence }
                    .thenBy { it.evidence.startOffset }
            ),
            sourceId = sourceId,
            capturedAtEpochMs = capturedAtEpochMs
        )
    }

    private fun classify(text: String, isQuestion: Boolean): SignalCategory = when {
        text.length < 3 || containsAny(text, listOf("subscribe", "cookie settings", "all rights reserved", "skip to content")) ->
            SignalCategory.NOISE
        isExplicitDeadline(text) -> SignalCategory.DEADLINE
        containsAny(text, listOf("decided", "we will use", "we'll use", "agreed to", "the decision is", "chosen option")) ->
            SignalCategory.DECISION
        containsAny(text, listOf("blocked", "blocker", "at risk", "risk:", "build failed", "tests failed", "deployment failed", "request failed", "cannot proceed", "won't work")) ->
            SignalCategory.RISK
        containsAny(text, listOf("changed", "updated", "replaced", "now uses", "no longer", "instead of")) ->
            SignalCategory.CHANGE
        containsAny(text, listOf("todo:", "to do:", "action:", "remember to ", "next step", "i will ", "we should ", "you must ", "we must ", "must:")) ||
            Regex("^(?:please\\s+)?(?:update|review|send|check|add|remove|create|test|run|confirm|prepare|fix|install|open|close|compare|document|build|deploy|share|verify|choose|select|read|write|submit|attach|reply|schedule|cancel|restore|enable|disable)\\b").containsMatchIn(text) ||
            Regex("\\bplease\\s+(?:update|review|send|check|add|remove|create|test|run|confirm|prepare|fix|install|open|close|compare|document|build|deploy|share|verify|choose|select|read|write|submit|attach|reply|schedule|cancel|restore|enable|disable)\\b").containsMatchIn(text) ->
            SignalCategory.ACTION
        isQuestion && !containsAny(text, listOf("what is", "who is", "where is")) -> SignalCategory.UNCERTAIN
        text.split(Regex("\\s+")).size <= 2 -> SignalCategory.UNCERTAIN
        else -> SignalCategory.REFERENCE
    }

    private fun isExplicitDeadline(text: String): Boolean {
        val date = "(?:today|tomorrow|monday|tuesday|wednesday|thursday|friday|saturday|sunday|" +
            "\\d{4}-\\d{2}-\\d{2}|\\d{4}\\s+\\d{2}\\s+\\d{2}|\\d{1,2}(?:st|nd|rd|th)?(?:\\s+(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?))?|" +
            "(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\\s+\\d{1,2})"
        return Regex("\\b(?:deadline\\s+(?:is\\s+)?|due\\s+(?:by|on)\\s+)(?:the\\s+)?$date\\b")
            .containsMatchIn(text)
    }

    private fun confidenceFor(category: SignalCategory, text: String): Double = when (category) {
        SignalCategory.NOISE -> 0.92
        SignalCategory.DEADLINE, SignalCategory.DECISION, SignalCategory.RISK -> 0.88
        SignalCategory.CHANGE, SignalCategory.ACTION -> 0.82
        SignalCategory.REFERENCE -> if (text.length >= 24) 0.72 else 0.58
        SignalCategory.UNCERTAIN -> 0.35
    }

    private fun splitWithOffsets(text: String): List<Triple<Int, Int, String>> {
        val result = mutableListOf<Triple<Int, Int, String>>()
        val matcher = Regex("[^\\n.!?]+(?:[.!?]+|$)|[^\\n]+$").toPattern().matcher(text)
        while (matcher.find()) result += Triple(matcher.start(), matcher.end(), matcher.group())
        return result
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().replace(Regex("\\s+"), " ")

    private fun containsAny(text: String, phrases: List<String>): Boolean = phrases.any(text::contains)
}
