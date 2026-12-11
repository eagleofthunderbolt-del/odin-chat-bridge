package org.odin.chatbridge.signal

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Local-only inbox. Original evidence and source offsets are preserved. */
object SignalInboxStore {
    private const val PREFS = "odin_signal_inbox"
    private const val KEY_ITEMS = "items"

    @Synchronized fun add(context: Context, items: List<SignalCandidate>) {
        val merged = (read(context).associateBy { it.id } + items.associateBy { it.id }).values
            .sortedByDescending { it.evidence.capturedAtEpochMs }.take(100)
        write(context, merged)
    }

    @Synchronized fun all(context: Context): List<SignalCandidate> = read(context)

    @Synchronized fun allDismissed(context: Context): List<SignalCandidate> =
        read(context).filter { it.dismissed }
            .sortedByDescending { it.evidence.capturedAtEpochMs }

    @Synchronized fun recent(context: Context): List<SignalCandidate> =
        read(context).filterNot { it.dismissed }
            .sortedWith(compareByDescending<SignalCandidate> { it.pinned }
                .thenByDescending { it.score }.thenByDescending { it.evidence.capturedAtEpochMs })

    @Synchronized fun update(context: Context, item: SignalCandidate) {
        write(context, read(context).map { if (it.id == item.id) item else it })
    }

    private fun read(context: Context): List<SignalCandidate> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ITEMS, "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                val e = o.optJSONObject("evidence") ?: return@mapNotNull null
                SignalCandidate(
                    id = o.optString("id"),
                    category = SignalCategory.valueOf(o.optString("category")),
                    summary = o.optString("summary"),
                    evidence = SignalEvidence(e.optString("sourceId"), e.optLong("capturedAtEpochMs"),
                        e.optString("originalText"), e.optInt("startOffset"), e.optInt("endOffset")),
                    relevance = o.optInt("relevance"), novelty = o.optInt("novelty"),
                    urgency = o.optInt("urgency"), freshness = o.optInt("freshness"),
                    confidence = o.optDouble("confidence"), duplicateCount = o.optInt("duplicateCount", 1),
                    explanation = o.optString("explanation"), pinned = o.optBoolean("pinned"),
                    dismissed = o.optBoolean("dismissed")
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun write(context: Context, items: List<SignalCandidate>) {
        val a = JSONArray()
        items.forEach { item ->
            val evidence = JSONObject().put("sourceId", item.evidence.sourceId)
                .put("capturedAtEpochMs", item.evidence.capturedAtEpochMs)
                .put("originalText", item.evidence.originalText)
                .put("startOffset", item.evidence.startOffset).put("endOffset", item.evidence.endOffset)
            a.put(JSONObject().put("id", item.id).put("category", item.category.name)
                .put("summary", item.summary).put("evidence", evidence)
                .put("relevance", item.relevance).put("novelty", item.novelty)
                .put("urgency", item.urgency).put("freshness", item.freshness)
                .put("confidence", item.confidence).put("duplicateCount", item.duplicateCount)
                .put("explanation", item.explanation).put("pinned", item.pinned)
                .put("dismissed", item.dismissed))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ITEMS, a.toString()).apply()
    }
}
