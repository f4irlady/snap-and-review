package com.zhengxu.snapreview.ui.agent

sealed class ChatItem {
    data class User(val text: String) : ChatItem()
    data class Assistant(val text: String) : ChatItem()
    data class ToolRun(val name: String, val result: String) : ChatItem()
    data class Pending(val preview: String) : ChatItem()
}
