package io.github.raulkivi.sosin.history

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow

class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {
    /** Newest first. */
    val entries: StateFlow<List<HistoryEntry>> = repository.entries

    private var removed: List<HistoryEntry> = emptyList()

    fun delete(id: Long) {
        removed = entries.value.filter { it.id == id }
        repository.delete(id)
    }

    fun clear() {
        removed = entries.value
        repository.clear()
    }

    /** Brings back what the latest [delete] or [clear] removed; works once. */
    fun undo() {
        repository.restore(removed)
        removed = emptyList()
    }
}
