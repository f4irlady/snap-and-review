package com.zhengxu.snapreview.agent

import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.zhengxu.snapreview.agent.dto.ChatMessage
import com.zhengxu.snapreview.agent.dto.ChatRequest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The ReAct-style loop, deliberately narrow: at most [MAX_STEPS] model turns,
 * six tools, and every write pauses for explicit user approval.
 */
class AgentOrchestrator(
    private val registry: ToolRegistry,
    private val tracer: AgentTracer? = null
) {

    fun systemPrompt(): String = """
        你是 Snap & Review 的错题助手，运行在用户手机上。
        规则：
        1. 只通过提供的工具操作用户的本地错题库，不要编造数据。
        2. 一次请求最多 ${MAX_STEPS} 步，能一步完成就不要多步。
        3. 创建、改期、导出属于写操作，工具会先给用户确认，你只需发起调用。
        4. 工具返回 JSON；若返回 error，简短说明原因，不要重复失败调用。
        5. 用简体中文回答，语气简洁，不要输出 markdown 表格。
    """.trimIndent()

    suspend fun run(
        runId: String,
        api: LlmApi,
        apiKey: String,
        model: String,
        messages: MutableList<ChatMessage>,
        userText: String,
        confirm: suspend (PendingWrite) -> Boolean,
        onAssistantText: (String) -> Unit = {},
        onPending: (PendingWrite) -> Unit = {},
        onToolFinished: (String, String) -> Unit = { _, _ -> }
    ): AgentOutcome {
        messages.add(ChatMessage(role = ChatMessage.ROLE_USER, content = userText))

        var step = 0
        var finalText = ""
        var lastError: String? = null

        while (step < MAX_STEPS) {
            val started = System.currentTimeMillis()
            val response = try {
                api.chat("Bearer $apiKey", ChatRequest(model = model, messages = messages.toList(), tools = specs()))
            } catch (t: Throwable) {
                Log.w(TAG, "chat call failed", t)
                lastError = describeFailure(t)
                break
            }

            if (response.error?.message != null) {
                lastError = response.error.message
                break
            }

            val message = response.choices.firstOrNull()?.message
            if (message == null) {
                lastError = "模型没有返回内容"
                break
            }

            messages.add(message)
            tracer?.record(runId, step, "assistant", null, message.content ?: "", null, System.currentTimeMillis() - started)

            val calls = message.toolCalls
            if (calls.isNullOrEmpty()) {
                finalText = message.content.orEmpty().trim()
                onAssistantText(finalText)
                break
            }

            for (call in calls) {
                val callStarted = System.currentTimeMillis()
                val tool = registry.find(call.function.name)
                if (tool == null) {
                    val unknown = """{"error":"未知工具"}"""
                    messages.add(toolMessage(call.id, unknown))
                    tracer?.record(runId, step, "tool", call.function.name, call.function.arguments, unknown, 0)
                    continue
                }

                val args = parseArgs(call.function.arguments)
                var result: String
                if (tool.isWrite) {
                    val pending = PendingWrite(
                        toolName = tool.name,
                        preview = tool.describe(args),
                        args = args
                    )
                    onPending(pending)
                    val approved = confirm(pending)
                    result = if (approved) {
                        runToolSafely(tool, args)
                    } else {
                        """{"status":"rejected_by_user"}"""
                    }
                } else {
                    result = runToolSafely(tool, args)
                }

                val elapsed = System.currentTimeMillis() - callStarted
                messages.add(toolMessage(call.id, result))
                tracer?.record(runId, step, "tool", tool.name, args.toString(), result, elapsed)
                onToolFinished(tool.name, result)
            }
            step++
        }

        if (finalText.isBlank() && lastError == null) {
            finalText = fallbackSummary(step)
        }
        return AgentOutcome(
            finalText = if (lastError != null) "调用失败：$lastError" else finalText,
            stepCount = step,
            errorMessage = lastError
        )
    }

    private suspend fun runToolSafely(tool: Tool, args: JsonObject): String = try {
        tool.execute(args)
    } catch (t: Throwable) {
        Log.w(TAG, "tool ${tool.name} failed", t)
        """{"error":"工具执行失败：${t.message ?: "unknown"}"}"""
    }

    private fun specs() = registry.all().map { it.toSpec() }

    private fun parseArgs(raw: String): JsonObject = try {
        JsonParser.parseString(raw.ifBlank { "{}" }).asJsonObject
    } catch (t: Throwable) {
        JsonObject()
    }

    private fun toolMessage(callId: String, content: String): ChatMessage =
        ChatMessage(role = ChatMessage.ROLE_TOOL, content = content, toolCallId = callId)

    private fun fallbackSummary(steps: Int): String =
        if (steps == 0) "没有执行任何操作。"
        else "已完成 $steps 步操作，展开上面的执行记录可以看到每一步的输入和输出。"

    private fun describeFailure(t: Throwable): String {
        val message = t.message ?: t.javaClass.simpleName
        return when {
            message.contains("401") -> "API Key 无效或已过期，请到设置里检查。"
            message.contains("429") -> "请求太频繁，被服务端限流了，请稍后再试。"
            message.contains("timeout", ignoreCase = true) -> "网络超时，检查网络后重试。"
            message.contains("Unable to resolve host", ignoreCase = true) -> "无法连接网络，离线功能仍可正常使用。"
            else -> message
        }
    }

    companion object {
        const val MAX_STEPS = 4
        private const val TAG = "AgentOrchestrator"

        private val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

        fun nowLabel(): String = formatter.format(Date())
    }
}

interface AgentTracer {
    suspend fun record(
        runId: String,
        stepIndex: Int,
        role: String,
        name: String?,
        payload: String,
        resultSummary: String?,
        durationMs: Long
    )
}
