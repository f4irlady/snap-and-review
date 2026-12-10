package com.zhengxu.snapreview.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ReviewEventDao {

    @Insert
    suspend fun insert(event: ReviewEvent): Long

    @Query("SELECT * FROM review_events WHERE entryId = :entryId ORDER BY at DESC")
    suspend fun forEntry(entryId: Long): List<ReviewEvent>

    @Query("SELECT COUNT(*) FROM review_events WHERE action = :action AND at >= :since")
    suspend fun countActionSince(action: String, since: Long): Int
}
