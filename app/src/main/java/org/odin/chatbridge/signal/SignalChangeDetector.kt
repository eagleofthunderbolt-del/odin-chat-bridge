package org.odin.chatbridge.signal

import java.util.Locale

enum class SignalChangeType { NEW, UNCHANGED, CHANGED, CONFLICT }

data class SignalChange(val candidateId: String, val type: SignalChangeType, val relatedCandidateId: String? = null)

/**
 * Conservative text-level comparison of distinct, explicitly supplied captures.
 * A conflict is only emitted when the statements have the same normalized content
 * after removing a recognized negation and its auxiliary verb.
 */
object SignalChangeDetector {
    private val negationWords = setOf("not", "no", "never", "without")
    private val auxiliaryWords = setOf(
        "do", "does", "did", "is", "are", "am", "was", "were",
        "will", "would", "can", "could", "should", "must", "may", "might"
    )
    private val contractionExpansions = listOf(
        "don't" to "do not", "doesn't" to "does not", "didn't" to "did not",
        "isn't" to "is not", "aren't" to "are not", "wasn't" to "was not",
        "weren't" to "were not", "won't" to "will not", "wouldn't" to "would not",
        "can't" to "can not", "cannot" to "can not", "couldn't" to "could not",
        "shouldn't" to "should not", "mustn't" to "must not"
    )

    fun analyze(items: List<SignalCandidate>): Map<String, SignalChange> {
        val ordered = items.sortedWith(compareBy<SignalCandidate> { it.evidence.capturedAtEpochMs }.thenBy { it.evidence.startOffset })
        val result = linkedMapOf<String, SignalChange>()
        ordered.forEach { current ->
            val previous = ordered.filter {
                it.id != current.id && it.evidence.sourceId != current.evidence.sourceId &&
                    it.evidence.capturedAtEpochMs <= current.evidence.capturedAtEpochMs
            }
            val currentText = normalize(current.evidence.originalText)
            val exact = previous.lastOrNull { normalize(it.evidence.originalText) == currentText }
            if (exact != null) {
                result[current.id] = SignalChange(current.id, SignalChangeType.UNCHANGED, exact.id)
                return@forEach
            }

            val currentSignature = contradictionSignature(current.evidence.originalText)
            val conflict = if (currentSignature == null) null else previous.lastOrNull { old ->
                contradictionSignature(old.evidence.originalText)?.let { oldSignature ->
                    oldSignature.first == currentSignature.first && oldSignature.second != currentSignature.second
                } == true
            }
            if (conflict != null) {
                result[current.id] = SignalChange(current.id, SignalChangeType.CONFLICT, conflict.id)
                return@forEach
            }

            val currentTokens = currentText.split(" ").filter(String::isNotBlank).toSet()
            val changed = previous.lastOrNull { old ->
                val oldTokens = normalize(old.evidence.originalText).split(" ").filter(String::isNotBlank).toSet()
                val common = (oldTokens intersect currentTokens).size
                val union = (oldTokens union currentTokens).size
                common >= 2 && union > 0 && common.toDouble() / union >= 0.5
            }
            result[current.id] = if (changed != null) SignalChange(current.id, SignalChangeType.CHANGED, changed.id)
                else SignalChange(current.id, SignalChangeType.NEW)
        }
        return result
    }

    private fun contradictionSignature(value: String): Pair<String, Boolean>? {
        var expanded = value.lowercase(Locale.ROOT)
        contractionExpansions.forEach { (contracted, expandedForm) ->
            expanded = expanded.replace(Regex("\\b${Regex.escape(contracted)}\\b"), expandedForm)
        }
        val tokens = normalize(expanded).split(" ").filter(String::isNotBlank)
        val negative = tokens.any { it in negationWords }
        if (!negative) return null
        val base = tokens.filterNot { it in negationWords || it in auxiliaryWords }.joinToString(" ")
        if (base.length < 5) return null
        return base to negative
    }

    private fun normalize(value: String): String = value.lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().replace(Regex("\\s+"), " ")
}
