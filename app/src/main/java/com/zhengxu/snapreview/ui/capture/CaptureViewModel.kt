package com.zhengxu.snapreview.ui.capture

import android.net.Uri
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zhengxu.snapreview.data.model.ErrorType
import com.zhengxu.snapreview.data.repo.EntryRepository
import com.zhengxu.snapreview.data.storage.ImageStore
import com.zhengxu.snapreview.domain.TextExtractor
import kotlinx.coroutines.launch

data class CaptureUiState(
    val imagePath: String? = null,
    val text: String = "",
    val busy: Boolean = false,
    val statusMessage: String? = null,
    val saved: Boolean = false
)

class CaptureViewModel(
    private val repository: EntryRepository,
    private val imageStore: ImageStore,
    private val textExtractor: TextExtractor
) : ViewModel() {

    private val _state = MutableLiveData(CaptureUiState())
    val state: LiveData<CaptureUiState> = _state

    fun onImageReceived(uri: Uri) {
        _state.value = _state.value?.copy(busy = true, statusMessage = null)
        viewModelScope.launch {
            val path = imageStore.import(uri)
            if (path == null) {
                _state.value = _state.value?.copy(busy = false, statusMessage = "图片读取失败")
                return@launch
            }
            _state.value = _state.value?.copy(imagePath = path, busy = true, statusMessage = OCR_RUNNING)

            val text = imageStore.uriOf(path)?.let { textExtractor.extract(it) }
            val current = _state.value ?: CaptureUiState()
            _state.value = current.copy(
                busy = false,
                text = if (current.text.isBlank() && !text.isNullOrBlank()) text else current.text,
                statusMessage = if (text.isNullOrBlank()) OCR_FAILED else null
            )
        }
    }

    fun setText(value: String) {
        val current = _state.value ?: CaptureUiState()
        if (current.text != value) _state.value = current.copy(text = value)
    }

    fun save(course: String, errorType: ErrorType, note: String) {
        val current = _state.value ?: CaptureUiState()
        if (current.text.isBlank()) {
            _state.value = current.copy(statusMessage = "题目文字不能为空")
            return
        }
        viewModelScope.launch {
            repository.create(
                text = current.text,
                course = course,
                errorType = errorType.id,
                note = note,
                imagePath = current.imagePath
            )
            _state.value = CaptureUiState(saved = true)
        }
    }

    fun consumeSaved() {
        val current = _state.value ?: return
        if (current.saved) _state.value = current.copy(saved = false)
    }

    private companion object {
        const val OCR_RUNNING = "正在本地识别文字…"
        const val OCR_FAILED = "没认出文字，请手动输入（原图已保留）"
    }
}
