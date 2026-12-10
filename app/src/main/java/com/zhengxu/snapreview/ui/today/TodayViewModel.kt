package com.zhengxu.snapreview.ui.today

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.zhengxu.snapreview.data.db.Entry
import com.zhengxu.snapreview.data.repo.EntryRepository
import com.zhengxu.snapreview.domain.ReminderScheduler
import com.zhengxu.snapreview.domain.SheetExporter
import java.io.File
import kotlinx.coroutines.launch

class TodayViewModel(
    private val repository: EntryRepository,
    private val scheduler: ReminderScheduler,
    private val exporter: SheetExporter
) : ViewModel() {

    private val now = MutableLiveData(System.currentTimeMillis())
    private val showingAll = MutableLiveData(false)

    /** Two scopes: what is due now, and everything ever captured. */
    val list: LiveData<List<Entry>> = showingAll.switchMap { all ->
        if (all) {
            repository.observeAll().asLiveData()
        } else {
            now.switchMap { moment -> repository.observeDue(moment).asLiveData() }
        }
    }

    val isShowingAll: LiveData<Boolean> = showingAll

    private val _exported = MutableLiveData<File?>()
    val exported: LiveData<File?> = _exported

    fun toggleScope() {
        showingAll.value = showingAll.value != true
    }

    fun refresh() {
        now.value = System.currentTimeMillis()
    }

    fun acknowledge(entry: Entry) {
        viewModelScope.launch {
            val updated = repository.acknowledge(entry)
            if (updated != null) scheduler.schedule(updated) else scheduler.cancel(entry.id)
            refresh()
        }
    }

    fun dismiss(entry: Entry) {
        viewModelScope.launch {
            repository.dismiss(entry)
            scheduler.cancel(entry.id)
            refresh()
        }
    }

    fun export(entries: List<Entry>) {
        viewModelScope.launch {
            _exported.value = exporter.export(entries)
        }
    }

    fun consumeExport() {
        _exported.value = null
    }
}
