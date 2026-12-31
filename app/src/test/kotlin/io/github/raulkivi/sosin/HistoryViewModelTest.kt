package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.history.HistoryViewModel
import io.github.raulkivi.sosin.history.QuickMessages
import io.github.raulkivi.sosin.history.QuickMessagesViewModel
import io.github.raulkivi.sosin.history.StoredHistoryRepository
import io.github.raulkivi.sosin.history.StoredQuickMessageRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryViewModelTest {
    private val repository = StoredHistoryRepository(FakeTextStorage(), FakeClock())
    private val vm = HistoryViewModel(repository)

    @Test
    fun `shows the stored history newest first and follows new messages`() {
        repository.record(Direction.SENT, "one")
        repository.record(Direction.RECEIVED, "two")
        assertEquals(listOf("two", "one"), vm.entries.value.map { it.text })
    }

    @Test
    fun `delete removes one entry`() {
        val one = repository.record(Direction.SENT, "one")!!
        repository.record(Direction.RECEIVED, "two")
        vm.delete(one)
        assertEquals(listOf("two"), repository.entries.value.map { it.text })
    }

    @Test
    fun `undo brings back the entry that was just deleted`() {
        val one = repository.record(Direction.SENT, "one")!!
        repository.record(Direction.RECEIVED, "two")
        vm.delete(one)
        vm.undo()
        assertEquals(listOf("two", "one"), vm.entries.value.map { it.text })
    }

    @Test
    fun `undo brings back a cleared history`() {
        repository.record(Direction.SENT, "one")
        repository.record(Direction.RECEIVED, "two")
        vm.clear()
        vm.undo()
        assertEquals(listOf("two", "one"), vm.entries.value.map { it.text })
    }

    @Test
    fun `undo works once and only for the latest removal`() {
        val one = repository.record(Direction.SENT, "one")!!
        val two = repository.record(Direction.RECEIVED, "two")!!
        vm.delete(one)
        vm.delete(two)
        vm.undo()
        vm.undo()
        assertEquals(listOf("two"), vm.entries.value.map { it.text })
    }

    @Test
    fun `clear removes all entries`() {
        repository.record(Direction.SENT, "one")
        repository.record(Direction.RECEIVED, "two")
        vm.clear()
        assertEquals(emptyList<String>(), vm.entries.value.map { it.text })
    }
}

class QuickMessagesViewModelTest {
    private val repository = StoredQuickMessageRepository(FakeTextStorage())
    private val vm = QuickMessagesViewModel(repository)

    @Test
    fun `shows the stored quick messages`() {
        assertEquals(QuickMessages.DEFAULTS, vm.messages.value)
    }

    @Test
    fun `add and remove change the stored list`() {
        vm.add("on my way")
        vm.remove("OK")
        assertEquals(listOf("SOS", "HELP", "TERE", "on my way"), repository.messages.value)
        assertEquals(repository.messages.value, vm.messages.value)
    }
}
