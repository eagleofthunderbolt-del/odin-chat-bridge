package org.odin.chatbridge.signal

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Small local-only inbox. Original evidence is retained with every candidate. */
object SignalInboxStore {
    private const val PREFS = "odin_signal_inbox"
    private const val KEY_ITEMS = "items"

    @Synchronized fun add(context: Context, items: List<SignalCandidate>) {
        val merged = (read(context).associateBy { it.id } + items.associateBy { it.id }).values
            .sortedByDescending { it.capturedAt }.take(100)
        write(context, merged)
    }

    @Synchronized fun recent(context: Context): List<SignalCandidate> =
        read(context).filterNot { it.dismissed }
            .sortedWith(compareByDescending<SignalCandidate> { it.pinned }
                .thenByDescending { it.score }.thenByDescending { it.capturedAt })

    @Synchronized fun update(context: Context, item: SignalCandidate) {
        write(context, read(context).map { if (it.id == item.id) item else it })
    }

    private fun read(context: Context): List<SignalCandidate> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ITEMS, "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                SignalCandidate(
                    o.optString("id"), SignalCategory.valueOf(o.optString("category")),
                    o.optString("summary"), o.optString("evidence"), o.optString("source"),
                    o.optLong("capturedAt"), o.optInt("score"), o.optInt("confidence"),
                    o.optString("reason"), o.optBoolean("pinned"), o.optBoolean("dismissed")
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun write(context: Context, items: List<SignalCandidate>) {
        val a = JSONArray()
        items.forEach { item ->
            a.put(JSONObject().put("id", item.id).put("category", item.category.name)
                .put("summary", item.summary).put("evidence", item.evidence)
                .put("source", item.source).put("capturedAt", item.capturedAt)
                .put("score", item.score).put("confidence", item.confidence)
                .put("reason", item.reason).put("pinned", item.pinned)
                .put("dismissed", item.dismissed))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_ITEMS, a.toString()).apply()
    }
}
