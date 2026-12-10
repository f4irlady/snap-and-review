package com.zhengxu.snapreview.ui.today

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.zhengxu.snapreview.R
import com.zhengxu.snapreview.databinding.FragmentTodayBinding
import com.zhengxu.snapreview.di.VmFactory
import com.zhengxu.snapreview.di.appContainer
import com.zhengxu.snapreview.ui.detail.DetailActivity

class TodayFragment : Fragment() {

    private var _binding: FragmentTodayBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TodayViewModel by viewModels {
        VmFactory {
            val container = appContainer
            TodayViewModel(
                container.entryRepository,
                container.reminderScheduler,
                container.sheetExporter
            )
        }
    }

    private lateinit var adapter: EntryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTodayBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val imageStore = appContainer.imageStore
        adapter = EntryAdapter(
            onClick = { entry -> DetailActivity.start(requireContext(), entry.id) },
            onReview = { entry -> viewModel.acknowledge(entry) },
            onLater = { entry -> viewModel.dismiss(entry) },
            loadThumbnail = { path -> imageStore.thumbnail(path, 600) }
        )
        binding.rvEntries.layoutManager = LinearLayoutManager(requireContext())
        binding.rvEntries.adapter = adapter

        viewModel.list.observe(viewLifecycleOwner) { entries ->
            adapter.submitList(entries)
            val empty = entries.isEmpty()
            binding.tvEmpty.visibility = if (empty) View.VISIBLE else View.GONE
            binding.rvEntries.visibility = if (empty) View.GONE else View.VISIBLE
            binding.tvEmpty.text = if (viewModel.isShowingAll.value == true) {
                "还没有任何错题。"
            } else {
                getString(R.string.today_empty)
            }
            binding.btnExport.isEnabled = !empty
            val scopeLabel = if (viewModel.isShowingAll.value == true) "条错题" else "条到期"
            binding.tvSummary.text = "${entries.size} $scopeLabel"
        }

        viewModel.isShowingAll.observe(viewLifecycleOwner) { all ->
            binding.btnToggle.text = if (all) "今日" else "全部"
            binding.tvSummary.text = "${viewModel.list.value?.size ?: 0} ${if (all) "条错题" else "条到期"}"
        }

        binding.btnToggle.setOnClickListener { viewModel.toggleScope() }

        binding.btnExport.setOnClickListener {
            val entries = viewModel.list.value.orEmpty()
            if (entries.isEmpty()) {
                Toast.makeText(requireContext(), R.string.today_empty, Toast.LENGTH_SHORT).show()
            } else {
                viewModel.export(entries)
            }
        }

        viewModel.exported.observe(viewLifecycleOwner) { file ->
            if (file != null) {
                share(file)
                viewModel.consumeExport()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun share(file: java.io.File) {
        val uri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.export_share_title)))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
