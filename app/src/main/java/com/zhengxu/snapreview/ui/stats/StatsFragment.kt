package com.zhengxu.snapreview.ui.stats

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.zhengxu.snapreview.R
import com.zhengxu.snapreview.databinding.FragmentStatsBinding
import com.zhengxu.snapreview.di.VmFactory
import com.zhengxu.snapreview.di.appContainer

class StatsFragment : Fragment() {

    private var _binding: FragmentStatsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StatsViewModel by viewModels {
        VmFactory {
            val container = appContainer
            StatsViewModel(container.entryRepository, container.sheetExporter)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.ui.observe(viewLifecycleOwner) { ui ->
            binding.tvTotal.text = ui.total.toString()
            binding.tvDue.text = ui.due.toString()
            binding.tvReviewed.text = ui.reviewedThisWeek.toString()

            binding.chartType.setData(
                ui.byType.map { row ->
                    Triple(row.first, row.second, ContextCompat.getColor(requireContext(), row.third))
                }
            )
            binding.chartCourse.setData(
                ui.byCourse.map { row ->
                    Triple(row.first, row.second, ContextCompat.getColor(requireContext(), R.color.primary))
                }
            )
        }

        binding.btnExportAll.setOnClickListener { viewModel.exportAll() }

        viewModel.exported.observe(viewLifecycleOwner) { file ->
            if (file != null) {
                share(file)
                viewModel.consumeExport()
            } else {
                Toast.makeText(requireContext(), R.string.stats_empty, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.load()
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
