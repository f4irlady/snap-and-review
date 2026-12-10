package com.zhengxu.snapreview.domain

import com.zhengxu.snapreview.data.db.Entry
import com.zhengxu.snapreview.data.model.EntryStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewSchedulerTest {

    private fun entry(stage: Int, dueAt: Long? = 0L): Entry = Entry(
        id = 1L,
        text = "sin(x)/x 的极限",
        course = "EE5415",
        errorType = "careless",
        createdAt = 0L,
        dueAt = dueAt,
        stage = stage
    )

    @Test
    fun firstDueDateIsOneDayLater() {
        val now = 1_000_000L
        assertEquals(now + ReviewScheduler.DAY_MS, ReviewScheduler.firstDueAt(now))
    }

    @Test
    fun intervalsAreOneThreeSeven() {
        assertEquals(1, ReviewScheduler.intervalDays(0))
        assertEquals(3, ReviewScheduler.intervalDays(1))
        assertEquals(7, ReviewScheduler.intervalDays(2))
    }

    @Test
    fun acknowledgingStageZeroMovesToThreeDays() {
        val now = 5_000_000L
        val updated = ReviewScheduler.applyReview(entry(stage = 0), now)
        assertEquals(1, updated.stage)
        assertEquals(now + 3 * ReviewScheduler.DAY_MS, updated.dueAt)
        assertEquals(EntryStatus.ACTIVE, updated.status)
        assertEquals(now, updated.lastReviewedAt)
    }

    @Test
    fun acknowledgingStageOneMovesToSevenDays() {
        val now = 6_000_000L
        val updated = ReviewScheduler.applyReview(entry(stage = 1), now)
        assertEquals(2, updated.stage)
        assertEquals(now + 7 * ReviewScheduler.DAY_MS, updated.dueAt)
    }

    @Test
    fun acknowledgingFinalStageArchives() {
        val now = 7_000_000L
        val updated = ReviewScheduler.applyReview(entry(stage = 2), now)
        assertEquals(3, updated.stage)
        assertEquals(EntryStatus.ARCHIVED, updated.status)
        assertNull(updated.dueAt)
    }

    @Test
    fun dismissingArchivesImmediately() {
        val updated = ReviewScheduler.archive(entry(stage = 1), 42L)
        assertEquals(EntryStatus.ARCHIVED, updated.status)
        assertNull(updated.dueAt)
        assertEquals(1, updated.stage)
    }

    @Test
    fun isDueOnlyForActiveEntriesInThePast() {
        val now = 10_000_000L
        assertTrue(ReviewScheduler.isDue(entry(stage = 0, dueAt = now - 1), now))
        assertTrue(!ReviewScheduler.isDue(entry(stage = 0, dueAt = now + 1), now))

        val archived = entry(stage = 0, dueAt = now - 1).copy(status = EntryStatus.ARCHIVED)
        assertTrue(!ReviewScheduler.isDue(archived, now))
    }
}
