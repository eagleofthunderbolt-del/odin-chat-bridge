package org.odin.chatbridge.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.BackoffPolicy
import androidx.work.workDataOf
import org.odin.chatbridge.MainActivity
import java.util.concurrent.TimeUnit

/**
 * Sequential background task executor. WorkManager persists jobs across process
 * death/reboot; the local queue preserves task state and progress for the UI.
 * Supported task handlers are deliberately explicit and user-approved.
 */
class BackgroundTaskWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.failure()
        val task = BackgroundTaskStore.get(applicationContext, taskId) ?: return Result.success()
        if (task.status == "CANCELLED" || task.status == "COMPLETED") return Result.success()

        val running = task.copy(status = "RUNNING", attempts = task.attempts + 1)
        BackgroundTaskStore.update(applicationContext, running)
        return try {
            when (task.type) {
                TASK_DRAFT_EXPIRY -> {
                    val expired = expireDraftIfDue()
                    if (!expired) {
                        BackgroundTaskStore.update(applicationContext,
                            running.copy(status = "RETRYING", detail = "Expiry time has not arrived; waiting"))
                        return Result.retry()
                    }
                }
                else -> {
                    BackgroundTaskStore.update(applicationContext,
                        running.copy(status = "FAILED", detail = "Unsupported task type"))
                    return Result.failure()
                }
            }
            BackgroundTaskStore.update(applicationContext, running.copy(status = "COMPLETED", detail = "Task completed"))
            Result.success()
        } catch (e: Exception) {
            BackgroundTaskStore.update(applicationContext,
                running.copy(status = "RETRYING", detail = e.message ?: "Temporary execution error"))
            Result.retry()
        }
    }

    /**
     * Returns false only when WorkManager started the job before its deadline.
     * Retry this request instead of replacing the worker's own unique work.
     */
    private fun expireDraftIfDue(): Boolean {
        val prefs = applicationContext.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val draft = prefs.getString(MainActivity.KEY_PENDING_DRAFT, null)
        val expiresAt = prefs.getLong(MainActivity.KEY_DRAFT_EXPIRES, 0L)
        if (draft.isNullOrBlank() || expiresAt <= 0L) return true
        if (System.currentTimeMillis() < expiresAt) return false
        prefs.edit().remove(MainActivity.KEY_PENDING_DRAFT)
            .remove(MainActivity.KEY_DRAFT_EXPIRES)
            .putString(MainActivity.KEY_LAST_RESULT, MainActivity.RESULT_EXPIRED).apply()
        return true
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        const val TASK_DRAFT_EXPIRY = "draft_expiry"
    }
}

object BackgroundWorkScheduler {
    private const val DRAFT_EXPIRY_WORK = "odin-draft-expiry"

    fun scheduleDraftExpiry(context: Context, delayMs: Long) {
        val app = context.applicationContext
        val runAt = System.currentTimeMillis() + delayMs.coerceAtLeast(0L)
        val task = BackgroundTaskStore.enqueue(app,
            BackgroundTaskWorker.TASK_DRAFT_EXPIRY, runAt, "Expire an abandoned prepared draft")
        val request = OneTimeWorkRequestBuilder<BackgroundTaskWorker>()
            .setInputData(workDataOf(BackgroundTaskWorker.KEY_TASK_ID to task.id))
            .setInitialDelay(delayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(app).enqueueUniqueWork(
            DRAFT_EXPIRY_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelDraftExpiry(context: Context) {
        val app = context.applicationContext
        BackgroundTaskStore.cancelType(app, BackgroundTaskWorker.TASK_DRAFT_EXPIRY)
        WorkManager.getInstance(app).cancelUniqueWork(DRAFT_EXPIRY_WORK)
    }

    fun getRecentTasks(context: Context): List<BackgroundTaskStore.Task> =
        BackgroundTaskStore.recent(context.applicationContext)
}
