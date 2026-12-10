package com.zhengxu.snapreview.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Append-only log of review actions; feeds the statistics screen. */
@Entity(tableName = "review_events", indices = [Index("entryId"), Index("at")])
data class ReviewEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val entryId: Long,
    val action: String,
    val at: Long,
    val stageBefore: Int,
    val stageAfter: Int
)
