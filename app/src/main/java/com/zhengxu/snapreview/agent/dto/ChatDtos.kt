package com.zhengxu.snapreview.agent.dto

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

/** OpenAI-compatible chat-completions payloads (works with DeepSeek and similar services). */

data class ChatMessage(
    val role: String,
    val content: String? = null,
    @SerializedName("tool_calls") val toolCalls: List<ToolCallDto>? = null,
    @SerializedName("tool_call_id") val toolCallId: String? = null,
    val name: String? = null
) {
    companion object {
        const val ROLE_SYSTEM = "system"
        const val ROLE_USER = "user"
        const val ROLE_ASSISTANT = "assistant"
        const val ROLE_TOOL = "tool"
    }
}

data class ToolCallDto(
    val id: String,
    val type: String = "function",
    val function: FunctionCallDto
)

data class FunctionCallDto(
    val name: String,
    val arguments: String = "{}"
)

data class ToolSpecDto(
    val type: String = "function",
    val function: FunctionSpecDto
)

data class FunctionSpecDto(
    val name: String,
    val description: String,
    val parameters: JsonObject
)

data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val tools: List<ToolSpecDto>? = null,
    @SerializedName("tool_choice") val toolChoice: String? = "auto",
    val temperature: Double? = 0.2,
    val stream: Boolean = false
)

data class ChatResponse(
    val choices: List<ChoiceDto> = emptyList(),
    val error: ApiErrorDto? = null
)

data class ChoiceDto(
    val message: ChatMessage? = null,
    @SerializedName("finish_reason") val finishReason: String? = null
)

data class ApiErrorDto(
    val message: String? = null,
    val type: String? = null,
    val code: String? = null
)
