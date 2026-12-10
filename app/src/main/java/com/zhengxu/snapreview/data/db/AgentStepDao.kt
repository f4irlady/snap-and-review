package com.zhengxu.snapreview.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface AgentStepDao {

    @Insert
    suspend fun insert(step: AgentStepEntity): Long

    @Query("SELECT * FROM agent_steps WHERE runId = :runId ORDER BY stepIndex ASC, id ASC")
    suspend fun forRun(runId: String): List<AgentStepEntity>

    @Query("SELECT * FROM agent_steps WHERE runId = :runId ORDER BY stepIndex ASC, id ASC")
    fun observeRun(runId: String): kotlinx.coroutines.flow.Flow<List<AgentStepEntity>>

    @Query("DELETE FROM agent_steps")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM agent_steps")
    suspend fun count(): Int
}
