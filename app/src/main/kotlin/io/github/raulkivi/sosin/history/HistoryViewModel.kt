package io.github.raulkivi.sosin.history

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow

class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {
    /** Newest first. */
    val entries: StateFlow<List<HistoryEntry>> = repository.entries

    fun delete(id: Long) = repository.delete(id)

    fun clear() = repository.clear()
}
