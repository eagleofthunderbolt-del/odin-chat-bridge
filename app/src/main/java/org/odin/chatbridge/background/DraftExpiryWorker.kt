package org.odin.chatbridge.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.odin.chatbridge.MainActivity
import java.util.concurrent.TimeUnit

/**
 * Durable, process-independent scheduling for local draft expiry.
 *
 * WorkManager persists this request across process death and device restarts.
 * The worker rechecks the stored deadline before changing state, so an older
 * scheduled run cannot accidentally delete a newer draft.
 */
class DraftExpiryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(
            MainActivity.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val draft = prefs.getString(MainActivity.KEY_PENDING_DRAFT, null)
        val expiresAt = prefs.getLong(MainActivity.KEY_DRAFT_EXPIRES, 0L)

        if (draft.isNullOrBlank() || expiresAt <= 0L) return Result.success()

        val remaining = expiresAt - System.currentTimeMillis()
        if (remaining > 0L) {
            BackgroundWorkScheduler.scheduleDraftExpiry(applicationContext, remaining)
            return Result.success()
        }

        prefs.edit()
            .remove(MainActivity.KEY_PENDING_DRAFT)
            .remove(MainActivity.KEY_DRAFT_EXPIRES)
            .putString(MainActivity.KEY_LAST_RESULT, MainActivity.RESULT_EXPIRED)
            .apply()
        return Result.success()
    }
}

/** Small public API for scheduling and cancelling ODIN's durable local jobs. */
object BackgroundWorkScheduler {
    private const val DRAFT_EXPIRY_WORK = "odin-draft-expiry"

    fun scheduleDraftExpiry(context: Context, delayMs: Long) {
        val request = OneTimeWorkRequestBuilder<DraftExpiryWorker>()
            .setInitialDelay(delayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(
                DRAFT_EXPIRY_WORK,
                ExistingWorkPolicy.REPLACE,
                request
            )
    }

    fun cancelDraftExpiry(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(DRAFT_EXPIRY_WORK)
    }
}
