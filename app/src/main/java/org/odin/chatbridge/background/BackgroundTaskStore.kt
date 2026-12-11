package org.odin.chatbridge.background

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Persistent, inspectable queue metadata stored locally on the device. */
object BackgroundTaskStore {
    private const val PREFS = "odin_background_tasks"
    private const val KEY_TASKS = "tasks"

    data class Task(
        val id: String,
        val type: String,
        val status: String,
        val createdAt: Long,
        val runAt: Long,
        val attempts: Int,
        val detail: String
    )

    @Synchronized
    fun enqueue(context: Context, type: String, runAt: Long, detail: String = ""): Task {
        val task = Task(UUID.randomUUID().toString(), type, "QUEUED",
            System.currentTimeMillis(), runAt, 0, detail)
        val all = read(context).filterNot { it.type == type && it.status in ACTIVE }
        write(context, all + task)
        return task
    }

    @Synchronized
    fun get(context: Context, id: String): Task? = read(context).firstOrNull { it.id == id }

    @Synchronized
    fun update(context: Context, task: Task) {
        write(context, read(context).map { if (it.id == task.id) task else it })
    }

    @Synchronized
    fun cancelType(context: Context, type: String) {
        write(context, read(context).map {
            if (it.type == type && it.status in ACTIVE) it.copy(status = "CANCELLED") else it
        })
    }

    @Synchronized
    fun recent(context: Context, limit: Int = 20): List<Task> =
        read(context).sortedByDescending { it.createdAt }.take(limit)

    private fun read(context: Context): List<Task> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TASKS, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                Task(o.optString("id"), o.optString("type"), o.optString("status"),
                    o.optLong("createdAt"), o.optLong("runAt"), o.optInt("attempts"),
                    o.optString("detail"))
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun write(context: Context, tasks: List<Task>) {
        val array = JSONArray()
        tasks.takeLast(100).forEach { t ->
            array.put(JSONObject().put("id", t.id).put("type", t.type)
                .put("status", t.status).put("createdAt", t.createdAt)
                .put("runAt", t.runAt).put("attempts", t.attempts)
                .put("detail", t.detail))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TASKS, array.toString()).apply()
    }

    private val ACTIVE = setOf("QUEUED", "RUNNING", "RETRYING")
}
