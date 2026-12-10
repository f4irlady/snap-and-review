package com.zhengxu.snapreview.agent

import com.google.gson.JsonObject
import com.zhengxu.snapreview.agent.dto.FunctionSpecDto
import com.zhengxu.snapreview.agent.dto.ToolSpecDto

/**
 * A tool the model may call. Every tool operates on the local database only;
 * none of them touches the network (see proposal, Table 1).
 */
class Tool(
    val name: String,
    val description: String,
    val parameters: JsonObject,
    val isWrite: Boolean,
    val describe: (JsonObject) -> String,
    val execute: suspend (JsonObject) -> String
) {
    fun toSpec(): ToolSpecDto =
        ToolSpecDto(function = FunctionSpecDto(name = name, description = description, parameters = parameters))
}

/** Small helper so tool implementations stay readable. */
class Args(private val json: JsonObject?) {

    fun string(key: String): String? =
        json?.get(key)?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() }

    fun long(key: String): Long? =
        json?.get(key)?.takeIf { !it.isJsonNull }?.let { runCatching { it.asLong }.getOrNull() }

    fun int(key: String, default: Int): Int = long(key)?.toInt() ?: default

    fun raw(): String = json?.toString() ?: "{}"
}

/** What the user is asked to approve before a write tool runs. */
data class PendingWrite(
    val toolName: String,
    val preview: String,
    val args: JsonObject
)

data class AgentOutcome(
    val finalText: String,
    val stepCount: Int,
    val errorMessage: String? = null
)
