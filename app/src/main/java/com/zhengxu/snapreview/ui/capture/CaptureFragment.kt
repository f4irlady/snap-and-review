package com.zhengxu.snapreview.ui.capture

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.zhengxu.snapreview.R
import com.zhengxu.snapreview.data.model.ErrorType
import com.zhengxu.snapreview.databinding.FragmentCaptureBinding
import com.zhengxu.snapreview.di.VmFactory
import com.zhengxu.snapreview.di.appContainer
import kotlinx.coroutines.launch

class CaptureFragment : Fragment() {

    private var _binding: FragmentCaptureBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CaptureViewModel by viewModels {
        VmFactory {
            val container = appContainer
            CaptureViewModel(container.entryRepository, container.imageStore, container.textExtractor)
        }
    }

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            uri?.let { viewModel.onImageReceived(it) }
        }

    // A hand-built ACTION_IMAGE_CAPTURE intent is used (instead of the TakePicture
    // contract) so we can grant the camera app write access to the FileProvider URI.
    private val takePicture =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                cameraUri?.let { viewModel.onImageReceived(it) }
            } else {
                cameraUri = null
            }
        }

    private var cameraUri: Uri? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCaptureBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val courses = resources.getStringArray(R.array.courses).toList()
        binding.etCourse.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, courses)
        )
        binding.etCourse.setText(courses.first(), false)

        binding.btnPick.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.btnCamera.setOnClickListener {
            val uri = appContainer.imageStore.newCameraUri()
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
                addFlags(
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            cameraUri = uri
            try {
                takePicture.launch(intent)
            } catch (e: ActivityNotFoundException) {
                cameraUri = null
                Toast.makeText(requireContext(), "没有找到相机应用", Toast.LENGTH_SHORT).show()
            }
        }

        binding.etText.doAfterTextChanged { editable -> viewModel.setText(editable?.toString().orEmpty()) }

        binding.btnSave.setOnClickListener { save() }

        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.tvOcrStatus.visibility =
                if (state.statusMessage == null) View.GONE else View.VISIBLE
            binding.tvOcrStatus.text = state.statusMessage
            binding.btnSave.isEnabled = !state.busy

            if (binding.etText.text?.toString() != state.text) {
                binding.etText.setText(state.text)
                binding.etText.setSelection(state.text.length)
            }
            state.imagePath?.let { renderImage(it) }
            if (state.saved) {
                Toast.makeText(requireContext(), R.string.saved, Toast.LENGTH_SHORT).show()
                resetForm()
                viewModel.consumeSaved()
            }
        }
    }

    private fun renderImage(relativePath: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            val bitmap = appContainer.imageStore.thumbnail(relativePath, 900)
            _binding?.imagePreview?.setImageBitmap(bitmap)
        }
    }

    private fun save() {
        val text = binding.etText.text?.toString().orEmpty()
        if (text.isBlank()) {
            Toast.makeText(requireContext(), R.string.need_text, Toast.LENGTH_SHORT).show()
            return
        }
        val course = binding.etCourse.text?.toString().orEmpty()
        val type = when (binding.chipGroup.checkedChipId) {
            R.id.chipConceptGap -> ErrorType.CONCEPT_GAP
            R.id.chipUnseen -> ErrorType.UNSEEN_METHOD
            else -> ErrorType.CARELESS
        }
        viewModel.save(course.ifBlank { "未分类" }, type, binding.etNote.text?.toString().orEmpty())
    }

    private fun resetForm() {
        binding.etText.setText("")
        binding.etNote.setText("")
        binding.imagePreview.setImageDrawable(null)
        binding.tvOcrStatus.visibility = View.GONE
        binding.chipCareless.isChecked = true
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
