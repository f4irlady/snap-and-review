package com.zhengxu.snapreview.domain

import com.zhengxu.snapreview.data.db.Entry
import com.zhengxu.snapreview.data.model.EntryStatus

/**
 * Pure scheduling rules: 1 / 3 / 7 days, then archived.
 * Kept free of Android APIs so it can be unit-tested on the JVM.
 */
object ReviewScheduler {

    const val DAY_MS = 24L * 60L * 60L * 1000L

    /** Day offsets by stage index: stage 0 -> 1 day, stage 1 -> 3 days, stage 2 -> 7 days. */
    val INTERVAL_DAYS = intArrayOf(1, 3, 7)

    const val MAX_STAGE = 2

    fun intervalDays(stage: Int): Int = INTERVAL_DAYS[stage.coerceIn(0, MAX_STAGE)]

    fun firstDueAt(now: Long): Long = now + INTERVAL_DAYS[0] * DAY_MS

    fun dueAtFor(stage: Int, from: Long): Long = from + intervalDays(stage) * DAY_MS

    fun nextStage(stage: Int): Int = stage + 1

    /** True when [stage] is the last interval, i.e. one more review archives the entry. */
    fun isFinishedAfter(stage: Int): Boolean = stage >= MAX_STAGE

    /**
     * Applies one successful review.
     * Returns the entry to persist; [EntryStatus.ARCHIVED] once the 7-day step is done.
     */
    fun applyReview(entry: Entry, now: Long): Entry {
        val next = nextStage(entry.stage)
        return if (isFinishedAfter(entry.stage)) {
            entry.copy(
                stage = next,
                status = EntryStatus.ARCHIVED,
                dueAt = null,
                lastReviewedAt = now
            )
        } else {
            entry.copy(
                stage = next,
                dueAt = dueAtFor(next, now),
                lastReviewedAt = now
            )
        }
    }

    fun archive(entry: Entry, now: Long): Entry = entry.copy(
        status = EntryStatus.ARCHIVED,
        dueAt = null,
        lastReviewedAt = now
    )

    fun isDue(entry: Entry, now: Long): Boolean =
        entry.status == EntryStatus.ACTIVE && entry.dueAt != null && entry.dueAt <= now
}
