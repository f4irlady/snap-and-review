package com.zhengxu.snapreview.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.zhengxu.snapreview.data.model.EntryStatus

@Entity(
    tableName = "entries",
    indices = [Index("status"), Index("dueAt"), Index("course")]
)
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val text: String,
    val course: String,
    val errorType: String,
    val note: String = "",
    val imagePath: String? = null,
    val createdAt: Long,
    val dueAt: Long? = null,
    val stage: Int = 0,
    val status: String = EntryStatus.ACTIVE,
    val lastReviewedAt: Long? = null
)
