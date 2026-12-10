package com.zhengxu.snapreview.ui.stats

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zhengxu.snapreview.data.db.Entry
import com.zhengxu.snapreview.data.model.ErrorType
import com.zhengxu.snapreview.data.repo.EntryRepository
import com.zhengxu.snapreview.domain.ReviewScheduler
import com.zhengxu.snapreview.domain.SheetExporter
import java.io.File
import kotlinx.coroutines.launch

data class StatsUi(
    val total: Int = 0,
    val due: Int = 0,
    val reviewedThisWeek: Int = 0,
    val byType: List<Triple<String, Int, Int>> = emptyList(),
    val byCourse: List<Triple<String, Int, Int>> = emptyList()
)

class StatsViewModel(
    private val repository: EntryRepository,
    private val exporter: SheetExporter
) : ViewModel() {

    private val _ui = MutableLiveData(StatsUi())
    val ui: LiveData<StatsUi> = _ui

    private val _exported = MutableLiveData<File?>()
    val exported: LiveData<File?> = _exported

    fun load() {
        viewModelScope.launch {
            val total = repository.totalCount()
            val due = repository.countDue()
            val reviewed = repository.reviewedSince(System.currentTimeMillis() - 7 * ReviewScheduler.DAY_MS)
            val byType = repository.countByErrorType().map { row ->
                val type = ErrorType.fromId(row.label)
                Triple(type.label, row.count, type.colorRes)
            }
            val byCourse = repository.countByCourse().map { Triple(it.label, it.count, 0) }
            _ui.value = StatsUi(total, due, reviewed, byType, byCourse)
        }
    }

    fun exportAll() {
        viewModelScope.launch {
            val entries: List<Entry> = repository.searchEntries(limit = 40)
            _exported.value = if (entries.isEmpty()) null else exporter.export(entries)
        }
    }

    fun consumeExport() {
        _exported.value = null
    }
}
