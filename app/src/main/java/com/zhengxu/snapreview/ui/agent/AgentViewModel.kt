package com.zhengxu.snapreview.ui.agent

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zhengxu.snapreview.agent.AgentOrchestrator
import com.zhengxu.snapreview.agent.LlmClientFactory
import com.zhengxu.snapreview.agent.PendingWrite
import com.zhengxu.snapreview.agent.dto.ChatMessage
import com.zhengxu.snapreview.di.AppContainer
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch

class AgentViewModel(private val container: AppContainer) : ViewModel() {

    private val orchestrator: AgentOrchestrator = container.orchestrator

    private val messages = mutableListOf<ChatItem>()
    private var pendingWrite: PendingWrite? = null

    private val _render = MutableLiveData<List<ChatItem>>(emptyList())
    val render: LiveData<List<ChatItem>> = _render

    private val _busy = MutableLiveData(false)
    val busy: LiveData<Boolean> = _busy

    private val history = mutableListOf<ChatMessage>()
    private var systemLoaded = false
    private var deferred: CompletableDeferred<Boolean>? = null

    fun hasApiKey(): Boolean = container.secretStore.getApiKey().isNotBlank()

    fun send(raw: String) {
        val text = raw.trim()
        if (text.isEmpty() || _busy.value == true) return

        if (!hasApiKey()) {
            append(
                ChatItem.Assistant(
                    "还没有配置 API Key。核心功能不依赖它，可以在设置里填入 DeepSeek 或其他 OpenAI 兼容服务的 Key。"
                )
            )
            return
        }

        append(ChatItem.User(text))
        _busy.value = true

        viewModelScope.launch {
            if (!systemLoaded) {
                history.add(
                    ChatMessage(role = ChatMessage.ROLE_SYSTEM, content = orchestrator.systemPrompt())
                )
                systemLoaded = true
            }
            val runId = UUID.randomUUID().toString()
            var sawAssistantText = false
            try {
                val api = LlmClientFactory.create(container.settings.baseUrl)
                val outcome = orchestrator.run(
                    runId = runId,
                    api = api,
                    apiKey = container.secretStore.getApiKey(),
                    model = container.settings.model,
                    messages = history,
                    userText = text,
                    confirm = { request -> awaitConfirmation(request) },
                    onAssistantText = { content ->
                        if (content.isNotBlank()) {
                            sawAssistantText = true
                            append(ChatItem.Assistant(content))
                        }
                    },
                    onPending = { request ->
                        pendingWrite = request
                        refreshRender()
                    },
                    onToolFinished = { name, result -> append(ChatItem.ToolRun(name, summarise(result))) }
                )
                if (!sawAssistantText && outcome.finalText.isNotBlank()) {
                    append(ChatItem.Assistant(outcome.finalText))
                }
            } catch (t: Throwable) {
                append(ChatItem.Assistant("出错了：${t.message ?: "未知错误"}"))
            } finally {
                pendingWrite = null
                deferred = null
                _busy.value = false
                refreshRender()
            }
        }
    }

    fun resolveConfirmation(approved: Boolean) {
        deferred?.complete(approved)
        pendingWrite = null
        if (!approved) append(ChatItem.Assistant("好的，这次操作没有执行。"))
        refreshRender()
    }

    private suspend fun awaitConfirmation(request: PendingWrite): Boolean {
        pendingWrite = request
        refreshRender()
        val waiter = CompletableDeferred<Boolean>()
        deferred = waiter
        return try {
            waiter.await()
        } finally {
            deferred = null
            pendingWrite = null
            refreshRender()
        }
    }

    private fun append(item: ChatItem) {
        messages.add(item)
        refreshRender()
    }

    private fun refreshRender() {
        val pending = pendingWrite
        _render.value = if (pending == null) {
            messages.toList()
        } else {
            messages.toList() + ChatItem.Pending(pending.preview)
        }
    }

    private fun summarise(json: String): String {
        val compact = json.replace(Regex("\\s+"), " ").trim()
        return if (compact.length <= 160) compact else compact.take(160) + "…"
    }
}
