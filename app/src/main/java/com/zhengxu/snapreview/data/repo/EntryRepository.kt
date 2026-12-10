package com.zhengxu.snapreview.data.repo

import com.zhengxu.snapreview.data.db.CountRow
import com.zhengxu.snapreview.data.db.Entry
import com.zhengxu.snapreview.data.db.EntryDao
import com.zhengxu.snapreview.data.db.ReviewEvent
import com.zhengxu.snapreview.data.db.ReviewEventDao
import com.zhengxu.snapreview.data.model.EntryStatus
import com.zhengxu.snapreview.domain.ReviewScheduler
import kotlinx.coroutines.flow.Flow

/**
 * Single entry point to entry data. The UI and the agent tools both go through here,
 * which is what lets the proposal claim "the agent cannot become a single point of failure".
 */
class EntryRepository(
    private val entryDao: EntryDao,
    private val eventDao: ReviewEventDao
) {

    fun observeAll(): Flow<List<Entry>> = entryDao.observeAll()

    fun observeActive(): Flow<List<Entry>> = entryDao.observeByStatus(EntryStatus.ACTIVE)

    fun observeDue(now: Long): Flow<List<Entry>> = entryDao.observeDue(now)

    fun observeById(id: Long): Flow<Entry?> = entryDao.observeById(id)

    suspend fun find(id: Long): Entry? = entryDao.findById(id)

    suspend fun all(): List<Entry> = entryDao.getAll()

    suspend fun searchEntries(
        course: String? = null,
        errorType: String? = null,
        keyword: String? = null,
        limit: Int = 20
    ): List<Entry> = entryDao.search(
        course = course?.takeIf { it.isNotBlank() },
        errorType = errorType?.takeIf { it.isNotBlank() },
        keyword = keyword?.takeIf { it.isNotBlank() },
        limit = limit.coerceIn(1, 100)
    )

    suspend fun create(
        text: String,
        course: String,
        errorType: String,
        note: String = "",
        imagePath: String? = null,
        now: Long = System.currentTimeMillis()
    ): Long {
        val entry = Entry(
            text = text.trim(),
            course = course.trim().ifBlank { "未分类" },
            errorType = errorType,
            note = note.trim(),
            imagePath = imagePath,
            createdAt = now,
            dueAt = ReviewScheduler.firstDueAt(now),
            stage = 0,
            status = EntryStatus.ACTIVE
        )
        return entryDao.insert(entry)
    }

    suspend fun update(entry: Entry) = entryDao.update(entry)

    suspend fun delete(entry: Entry) = entryDao.delete(entry)

    /** Marks a review as done. Returns the updated entry, or null when it was archived. */
    suspend fun acknowledge(entry: Entry, now: Long = System.currentTimeMillis()): Entry? {
        val updated = ReviewScheduler.applyReview(entry, now)
        entryDao.update(updated)
        eventDao.insert(
            ReviewEvent(
                entryId = entry.id,
                action = ACTION_ACK,
                at = now,
                stageBefore = entry.stage,
                stageAfter = updated.stage
            )
        )
        return if (updated.status == EntryStatus.ARCHIVED) null else updated
    }

    /** "Not now": archives the entry. */
    suspend fun dismiss(entry: Entry, now: Long = System.currentTimeMillis()) {
        val updated = ReviewScheduler.archive(entry, now)
        entryDao.update(updated)
        eventDao.insert(
            ReviewEvent(
                entryId = entry.id,
                action = ACTION_DISMISS,
                at = now,
                stageBefore = entry.stage,
                stageAfter = entry.stage
            )
        )
    }

    /** Used by the agent's schedule_review tool. */
    suspend fun reschedule(entry: Entry, inDays: Int, now: Long = System.currentTimeMillis()): Entry {
        val updated = entry.copy(
            status = EntryStatus.ACTIVE,
            dueAt = now + inDays.coerceIn(1, 60) * ReviewScheduler.DAY_MS
        )
        entryDao.update(updated)
        return updated
    }

    suspend fun countByErrorType(): List<CountRow> = entryDao.countByErrorType()

    suspend fun countByCourse(): List<CountRow> = entryDao.countByCourse()

    suspend fun totalCount(): Int = entryDao.totalCount()

    suspend fun countSince(since: Long): Int = entryDao.countSince(since)

    suspend fun countDue(now: Long = System.currentTimeMillis()): Int = entryDao.countDue(now)

    suspend fun reviewedSince(since: Long): Int = eventDao.countActionSince(ACTION_ACK, since)

    companion object {
        const val ACTION_ACK = "ACK"
        const val ACTION_DISMISS = "DISMISS"
    }
}
