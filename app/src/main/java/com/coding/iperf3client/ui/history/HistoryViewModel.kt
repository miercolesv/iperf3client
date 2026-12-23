package com.coding.iperf3client.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coding.iperf3client.data.ResultDao
import com.coding.iperf3client.data.TestResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(private val dao: ResultDao) : ViewModel() {
    /** Newest first, or null until they have been loaded. */
    val results: StateFlow<List<TestResult>?> =
        dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _deleted = MutableStateFlow<TestResult?>(null)

    /** The result deleted last, for as long as that can be undone. */
    val deleted: StateFlow<TestResult?> = _deleted.asStateFlow()

    fun result(id: Long): Flow<TestResult?> = dao.observe(id)

    fun delete(result: TestResult) {
        viewModelScope.launch {
            dao.delete(result.id)
            _deleted.value = result
        }
    }

    fun undoDelete() {
        val result = _deleted.value ?: return
        _deleted.value = null
        viewModelScope.launch { dao.save(result) }
    }

    fun forgetDeleted() {
        _deleted.value = null
    }
}
