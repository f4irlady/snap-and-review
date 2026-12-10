package com.zhengxu.snapreview.ui.agent

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.zhengxu.snapreview.databinding.FragmentAgentBinding
import com.zhengxu.snapreview.di.VmFactory
import com.zhengxu.snapreview.di.appContainer
import com.zhengxu.snapreview.ui.settings.SettingsActivity

class AgentFragment : Fragment() {

    private var _binding: FragmentAgentBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AgentViewModel by viewModels {
        VmFactory { AgentViewModel(appContainer) }
    }

    private lateinit var adapter: ChatAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAgentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ChatAdapter(
            onConfirm = { viewModel.resolveConfirmation(true) },
            onCancel = { viewModel.resolveConfirmation(false) }
        )
        binding.rvChat.layoutManager = LinearLayoutManager(requireContext()).apply {
            stackFromEnd = true
        }
        binding.rvChat.adapter = adapter

        viewModel.render.observe(viewLifecycleOwner) { items ->
            adapter.submit(items)
            binding.tvEmptyHint.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            if (items.isNotEmpty()) binding.rvChat.scrollToPosition(items.size - 1)
        }

        viewModel.busy.observe(viewLifecycleOwner) { busy ->
            binding.btnSend.isEnabled = !busy
            binding.btnSend.text = if (busy) "…" else getString(com.zhengxu.snapreview.R.string.agent_send)
        }

        binding.btnSend.setOnClickListener { send() }
        binding.etInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                send()
                true
            } else {
                false
            }
        }
    }

    private fun send() {
        val text = binding.etInput.text?.toString().orEmpty()
        if (text.isBlank()) {
            Toast.makeText(requireContext(), com.zhengxu.snapreview.R.string.agent_hint, Toast.LENGTH_SHORT).show()
            return
        }
        binding.etInput.setText("")
        if (!viewModel.hasApiKey()) {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
            return
        }
        viewModel.send(text)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
