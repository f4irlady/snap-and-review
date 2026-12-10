package com.zhengxu.snapreview.domain

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.zhengxu.snapreview.data.db.Entry
import com.zhengxu.snapreview.work.ReviewReminderWorker
import java.util.concurrent.TimeUnit

interface ReminderScheduler {
    fun schedule(entry: Entry)
    fun cancel(entryId: Long)
}

/**
 * WorkManager based reminders. WorkManager is inexact by design (Doze, OEM battery savers),
 * which is why the Today screen recomputes "due" from the database instead of trusting it.
 */
class WorkManagerReminderScheduler(private val context: Context) : ReminderScheduler {

    override fun schedule(entry: Entry) {
        val dueAt = entry.dueAt ?: return
        val delay = (dueAt - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<ReviewReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ReviewReminderWorker.KEY_ENTRY_ID to entry.id))
            .addTag(tagOf(entry.id))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(uniqueName(entry.id), ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancel(entryId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueName(entryId))
    }

    private fun uniqueName(entryId: Long) = "review-reminder-$entryId"

    private fun tagOf(entryId: Long) = "entry-$entryId"
}
