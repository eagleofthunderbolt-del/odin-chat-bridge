package org.odin.chatbridge.signal

import java.util.Locale

enum class SignalChangeType { NEW, UNCHANGED, CHANGED, CONFLICT }

data class SignalChange(val candidateId: String, val type: SignalChangeType, val relatedCandidateId: String? = null)

/** Conservative text-level comparison of distinct, explicitly supplied captures. */
object SignalChangeDetector {
    private val negations = setOf("do", "not", "no", "never", "dont", "doesnt", "wont")

    fun analyze(items: List<SignalCandidate>): Map<String, SignalChange> {
        val ordered = items.sortedWith(compareBy<SignalCandidate> { it.evidence.capturedAtEpochMs }.thenBy { it.evidence.startOffset })
        val result = linkedMapOf<String, SignalChange>()
        ordered.forEach { current ->
            val previous = ordered.filter {
                it.id != current.id && it.evidence.sourceId != current.evidence.sourceId &&
                    it.evidence.capturedAtEpochMs <= current.evidence.capturedAtEpochMs
            }
            val currentText = normalize(current.evidence.originalText)
            val currentTokens = currentText.split(" ").filter(String::isNotBlank).toSet()
            val exact = previous.lastOrNull { normalize(it.evidence.originalText) == currentText }
            if (exact != null) {
                result[current.id] = SignalChange(current.id, SignalChangeType.UNCHANGED, exact.id)
                return@forEach
            }
            val currentBase = currentTokens - negations
            val conflict = previous.lastOrNull { old ->
                val oldTokens = normalize(old.evidence.originalText).split(" ").filter(String::isNotBlank).toSet()
                oldTokens - negations == currentBase &&
                    oldTokens.any { it in negations } != currentTokens.any { it in negations }
            }
            if (conflict != null) {
                result[current.id] = SignalChange(current.id, SignalChangeType.CONFLICT, conflict.id)
                return@forEach
            }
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

    private fun normalize(value: String): String = value.lowercase(Locale.ROOT)
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().replace(Regex("\\s+"), " ")
}
