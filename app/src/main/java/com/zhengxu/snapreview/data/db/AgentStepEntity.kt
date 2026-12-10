package com.zhengxu.snapreview.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One line of the agent trace: what the model asked for, what the app actually did. */
@Entity(tableName = "agent_steps", indices = [Index("runId")])
data class AgentStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val runId: String,
    val stepIndex: Int,
    val role: String,
    val name: String? = null,
    val payload: String = "",
    val resultSummary: String? = null,
    val durationMs: Long = 0L,
    val createdAt: Long
)
