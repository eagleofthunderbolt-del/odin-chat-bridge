package org.odin.chatbridge.signal

import java.security.MessageDigest
import java.util.Locale

enum class SignalCategory { ACTION, DECISION, DEADLINE, CHANGE, RISK, REFERENCE, NOISE, UNCERTAIN }

data class SignalCandidate(
    val id: String,
    val category: SignalCategory,
    val summary: String,
    val evidence: String,
    val source: String,
    val capturedAt: Long,
    val score: Int,
    val confidence: Int,
    val reason: String,
    val pinned: Boolean = false,
    val dismissed: Boolean = false
)

/** Deterministic, on-device triage for content deliberately shared or captured by the user. */
object SignalEngine {
    private val action = Regex("\\b(todo|action item|please|must|need to|should|remember to|next step|do this|implement|fix|create|build|send|review)\\b", RegexOption.IGNORE_CASE)
    private val decision = Regex("\\b(decided|decision|we will|agreed|chosen|selected|approved|rejected|the plan is)\\b", RegexOption.IGNORE_CASE)
    private val deadline = Regex("\\b(deadline|due|by (today|tomorrow|monday|tuesday|wednesday|thursday|friday|saturday|sunday)|before (today|tomorrow)|\u000d?\\d{1,2}[:.]\\d{2}|\\b(today|tomorrow|next week)\\b)\\b", RegexOption.IGNORE_CASE)
    private val risk = Regex("\\b(error|failed|failure|blocked|blocker|warning|risk|unsafe|unresponsive|stuck|timeout|crash|not working)\\b", RegexOption.IGNORE_CASE)
    private val change = Regex("\\b(updated|changed|new version|now supports|no longer|replaced|removed|added)\\b", RegexOption.IGNORE_CASE)
    private val uiNoise = Regex("^(send|stop generating|regenerate|copy|share|like|dislike|edit message|new chat|chatgpt)$", RegexOption.IGNORE_CASE)

    fun analyze(text: String, source: String = "user_capture", capturedAt: Long = System.currentTimeMillis()): List<SignalCandidate> {
        val seen = HashSet<String>()
        return text.lineSequence().map { it.trim().trimStart('•', '-', '*', ' ', '\t') }
            .filter { it.length >= 4 }
            .mapNotNull { line ->
                val normalized = line.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
                if (normalized.isBlank() || !seen.add(normalized)) return@mapNotNull null
                val category = when {
                    uiNoise.matches(line) -> SignalCategory.NOISE
                    risk.containsMatchIn(line) -> SignalCategory.RISK
                    deadline.containsMatchIn(line) -> SignalCategory.DEADLINE
                    decision.containsMatchIn(line) -> SignalCategory.DECISION
                    action.containsMatchIn(line) -> SignalCategory.ACTION
                    change.containsMatchIn(line) -> SignalCategory.CHANGE
                    line.length >= 35 -> SignalCategory.REFERENCE
                    else -> SignalCategory.UNCERTAIN
                }
                val confidence = when (category) {
                    SignalCategory.NOISE -> 98
                    SignalCategory.RISK, SignalCategory.DEADLINE, SignalCategory.DECISION -> 82
                    SignalCategory.ACTION, SignalCategory.CHANGE -> 76
                    SignalCategory.REFERENCE -> 58
                    SignalCategory.UNCERTAIN -> 35
                }
                val urgency = if (category == SignalCategory.RISK || category == SignalCategory.DEADLINE) 25 else 0
                val score = (40 + urgency + (if (line.length in 35..240) 10 else 0) -
                    (if (category == SignalCategory.NOISE) 100 else 0)).coerceIn(0, 100)
                val reason = when (category) {
                    SignalCategory.RISK -> "Potential blocker or failure"
                    SignalCategory.DEADLINE -> "Time-sensitive wording detected"
                    SignalCategory.DECISION -> "Decision language detected"
                    SignalCategory.ACTION -> "Action language detected"
                    SignalCategory.CHANGE -> "Change language detected"
                    SignalCategory.REFERENCE -> "Potentially useful context"
                    SignalCategory.NOISE -> "Likely interface noise"
                    SignalCategory.UNCERTAIN -> "Insufficient classification evidence"
                }
                SignalCandidate(
                    id = digest("$source|$capturedAt|$normalized"),
                    category = category,
                    summary = line.take(180),
                    evidence = line,
                    source = source,
                    capturedAt = capturedAt,
                    score = score,
                    confidence = confidence,
                    reason = reason
                )
            }
            .toList()
            .sortedWith(compareByDescending<SignalCandidate> { it.pinned }
                .thenByDescending { it.score }.thenByDescending { it.confidence })
    }

    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray()).take(12).joinToString("") { "%02x".format(it) }
}
