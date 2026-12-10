package com.zhengxu.snapreview.ui.detail

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.zhengxu.snapreview.R
import com.zhengxu.snapreview.SnapReviewApp
import com.zhengxu.snapreview.data.db.Entry
import com.zhengxu.snapreview.data.model.ErrorType
import com.zhengxu.snapreview.databinding.ActivityDetailBinding
import kotlinx.coroutines.launch

class DetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding
    private val container by lazy { (application as SnapReviewApp).container }
    private var entry: Entry? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.detail_title)

        val id = intent.getLongExtra(EXTRA_ENTRY_ID, -1L)
        if (id <= 0L) {
            finish()
            return
        }

        lifecycleScope.launch {
            entry = container.entryRepository.find(id)
            entry?.let { bind(it) }
        }

        binding.btnSave.setOnClickListener { save() }
        binding.btnDelete.setOnClickListener { confirmDelete() }
    }

    private fun bind(item: Entry) {
        binding.etText.setText(item.text)
        binding.etCourse.setText(item.course)
        binding.etNote.setText(item.note)
        when (ErrorType.fromId(item.errorType)) {
            ErrorType.CONCEPT_GAP -> binding.chipConceptGap.isChecked = true
            ErrorType.UNSEEN_METHOD -> binding.chipUnseen.isChecked = true
            ErrorType.CARELESS -> binding.chipCareless.isChecked = true
        }
        binding.tvStage.text = "第 ${(item.stage + 1).coerceAtMost(3)} / 3 轮"

        val path = item.imagePath
        if (path == null) {
            binding.ivImage.visibility = View.GONE
        } else {
            lifecycleScope.launch {
                val bitmap = container.imageStore.thumbnail(path, 1400)
                if (bitmap != null) {
                    binding.ivImage.setImageBitmap(bitmap)
                    binding.ivImage.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun save() {
        val current = entry ?: return
        val text = binding.etText.text?.toString().orEmpty().trim()
        if (text.isEmpty()) {
            Toast.makeText(this, R.string.need_text, Toast.LENGTH_SHORT).show()
            return
        }
        val type = when (binding.chipGroup.checkedChipId) {
            R.id.chipConceptGap -> ErrorType.CONCEPT_GAP
            R.id.chipUnseen -> ErrorType.UNSEEN_METHOD
            else -> ErrorType.CARELESS
        }
        val updated = current.copy(
            text = text,
            course = binding.etCourse.text?.toString().orEmpty().ifBlank { "未分类" },
            note = binding.etNote.text?.toString().orEmpty(),
            errorType = type.id
        )
        lifecycleScope.launch {
            container.entryRepository.update(updated)
            Toast.makeText(this@DetailActivity, R.string.saved_changes, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun confirmDelete() {
        val current = entry ?: return
        MaterialAlertDialogBuilder(this)
            .setMessage(R.string.delete_confirm)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    container.entryRepository.delete(current)
                    container.reminderScheduler.cancel(current.id)
                    finish()
                }
            }
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    companion object {
        private const val EXTRA_ENTRY_ID = "extra_entry_id"

        fun start(context: Context, entryId: Long) {
            context.startActivity(
                Intent(context, DetailActivity::class.java).putExtra(EXTRA_ENTRY_ID, entryId)
            )
        }
    }
}
