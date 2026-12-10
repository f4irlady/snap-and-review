package com.zhengxu.snapreview.data.repo

import com.zhengxu.snapreview.data.db.AgentStepDao
import com.zhengxu.snapreview.data.db.AgentStepEntity
import kotlinx.coroutines.flow.Flow

class AgentTraceRepository(private val dao: AgentStepDao) {

    suspend fun append(step: AgentStepEntity) = dao.insert(step)

    fun observeRun(runId: String): Flow<List<AgentStepEntity>> = dao.observeRun(runId)

    suspend fun stepsOf(runId: String): List<AgentStepEntity> = dao.forRun(runId)

    suspend fun clear() = dao.clear()
}
