package com.zhengxu.snapreview.ui.agent

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.zhengxu.snapreview.databinding.ItemChatAssistantBinding
import com.zhengxu.snapreview.databinding.ItemChatPendingBinding
import com.zhengxu.snapreview.databinding.ItemChatToolBinding
import com.zhengxu.snapreview.databinding.ItemChatUserBinding

class ChatAdapter(
    private val onConfirm: () -> Unit,
    private val onCancel: () -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<ChatItem>()

    fun submit(list: List<ChatItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int = when (items[position]) {
        is ChatItem.User -> TYPE_USER
        is ChatItem.Assistant -> TYPE_ASSISTANT
        is ChatItem.ToolRun -> TYPE_TOOL
        is ChatItem.Pending -> TYPE_PENDING
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_USER -> UserHolder(ItemChatUserBinding.inflate(inflater, parent, false))
            TYPE_TOOL -> ToolHolder(ItemChatToolBinding.inflate(inflater, parent, false))
            TYPE_PENDING -> PendingHolder(ItemChatPendingBinding.inflate(inflater, parent, false))
            else -> AssistantHolder(ItemChatAssistantBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is ChatItem.User -> (holder as UserHolder).bind(item)
            is ChatItem.Assistant -> (holder as AssistantHolder).bind(item)
            is ChatItem.ToolRun -> (holder as ToolHolder).bind(item)
            is ChatItem.Pending -> (holder as PendingHolder).bind(item)
        }
    }

    class UserHolder(private val binding: ItemChatUserBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ChatItem.User) {
            binding.tvBubble.text = item.text
        }
    }

    class AssistantHolder(private val binding: ItemChatAssistantBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ChatItem.Assistant) {
            binding.tvBubble.text = item.text
        }
    }

    class ToolHolder(private val binding: ItemChatToolBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ChatItem.ToolRun) {
            binding.tvToolName.text = item.name
            binding.tvToolResult.text = item.result
        }
    }

    inner class PendingHolder(private val binding: ItemChatPendingBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ChatItem.Pending) {
            binding.tvPreview.text = item.preview
            binding.btnConfirmWrite.setOnClickListener { onConfirm() }
            binding.btnCancelWrite.setOnClickListener { onCancel() }
        }
    }

    private companion object {
        const val TYPE_USER = 0
        const val TYPE_ASSISTANT = 1
        const val TYPE_TOOL = 2
        const val TYPE_PENDING = 3
    }
}
