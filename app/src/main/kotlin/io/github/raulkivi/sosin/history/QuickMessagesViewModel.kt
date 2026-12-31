package io.github.raulkivi.sosin.history

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow

class QuickMessagesViewModel(private val repository: QuickMessageRepository) : ViewModel() {
    val messages: StateFlow<List<String>> = repository.messages

    fun add(text: String) = repository.add(text)

    fun remove(text: String) = repository.remove(text)
}
