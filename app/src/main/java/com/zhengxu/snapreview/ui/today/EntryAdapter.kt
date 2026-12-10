package com.zhengxu.snapreview.ui.today

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.zhengxu.snapreview.data.db.Entry
import com.zhengxu.snapreview.data.model.ErrorType
import com.zhengxu.snapreview.databinding.ItemEntryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class EntryAdapter(
    private val onClick: (Entry) -> Unit,
    private val onReview: (Entry) -> Unit,
    private val onLater: (Entry) -> Unit,
    private val loadThumbnail: suspend (String) -> Bitmap?
) : ListAdapter<Entry, EntryAdapter.VH>(DIFF) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val dateFormat = SimpleDateFormat("MM-dd", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        scope.cancel()
    }

    inner class VH(private val binding: ItemEntryBinding) : RecyclerView.ViewHolder(binding.root) {

        private var boundId: Long = -1L

        fun bind(entry: Entry) {
            boundId = entry.id
            val type = ErrorType.fromId(entry.errorType)
            val color = ContextCompat.getColor(itemView.context, type.colorRes)

            binding.tvType.text = type.label
            binding.tvType.backgroundTintList = ColorStateList.valueOf(color)
            binding.tvCourse.text = entry.course
            binding.tvText.text = entry.text
            binding.tvDue.text = dueLabel(entry)

            binding.btnReview.isEnabled = entry.dueAt != null
            binding.btnReview.setOnClickListener { onReview(entry) }
            binding.btnLater.setOnClickListener { onLater(entry) }
            itemView.setOnClickListener { onClick(entry) }

            val path = entry.imagePath
            if (path == null) {
                binding.ivThumb.visibility = View.GONE
            } else {
                binding.ivThumb.visibility = View.GONE
                scope.launch {
                    val bitmap = loadThumbnail(path)
                    if (boundId == entry.id && bitmap != null) {
                        binding.ivThumb.setImageBitmap(bitmap)
                        binding.ivThumb.visibility = View.VISIBLE
                    }
                }
            }
        }

        private fun dueLabel(entry: Entry): String {
            val due = entry.dueAt ?: return "已归档"
            val dayMs = 24L * 60 * 60 * 1000
            val days = ((due - System.currentTimeMillis()) / dayMs).toInt()
            return when {
                days < 0 -> "逾期 ${-days} 天"
                days == 0 -> "今天"
                else -> "${dateFormat.format(Date(due))} · $days 天后"
            }
        }
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<Entry>() {
            override fun areItemsTheSame(oldItem: Entry, newItem: Entry) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Entry, newItem: Entry) = oldItem == newItem
        }
    }
}
