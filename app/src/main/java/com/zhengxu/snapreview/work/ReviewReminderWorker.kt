package com.zhengxu.snapreview.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.zhengxu.snapreview.SnapReviewApp
import com.zhengxu.snapreview.data.model.EntryStatus
import com.zhengxu.snapreview.notify.NotificationHelper

class ReviewReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryId = inputData.getLong(KEY_ENTRY_ID, -1L)
        if (entryId <= 0L) return Result.success()

        val container = (applicationContext as SnapReviewApp).container
        // The user may have deleted or archived the entry in the meantime.
        val entry = container.entryRepository.find(entryId) ?: return Result.success()
        if (entry.status != EntryStatus.ACTIVE) return Result.success()

        NotificationHelper(applicationContext).showReviewReminder(entry)
        return Result.success()
    }

    companion object {
        const val KEY_ENTRY_ID = "entry_id"
    }
}
