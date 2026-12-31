package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.history.QuickMessages
import io.github.raulkivi.sosin.history.StoredQuickMessageRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoredQuickMessageRepositoryTest {
    private val storage = FakeTextStorage()
    private fun repository() = StoredQuickMessageRepository(storage)

    @Test
    fun `a new installation offers a few presets, and no SOS because that has its own button`() {
        assertEquals(listOf("OK", "HELP", "TERE"), repository().messages.value)
        assertEquals(QuickMessages.DEFAULTS, repository().messages.value)
    }

    @Test
    fun `an added message is appended, trimmed and survives a restart`() {
        repository().add("  on my way \n")
        assertEquals(QuickMessages.DEFAULTS + "on my way", repository().messages.value)
    }

    @Test
    fun `blank and already present messages are not added`() {
        val repository = repository()
        repository.add("   ")
        repository.add("ok")
        repository.add(" Tere ")
        assertEquals(QuickMessages.DEFAULTS, repository.messages.value)
    }

    @Test
    fun `a removed message stays removed after a restart, also a preset`() {
        repository().remove("OK")
        assertEquals(listOf("HELP", "TERE"), repository().messages.value)
    }

    @Test
    fun `removing every message leaves the list empty instead of restoring the presets`() {
        val repository = repository()
        QuickMessages.DEFAULTS.forEach(repository::remove)
        assertEquals(emptyList<String>(), repository.messages.value)
        assertEquals(emptyList<String>(), repository().messages.value)
    }

    @Test
    fun `no more than the maximum number of messages is kept`() {
        val repository = repository()
        (1..QuickMessages.MAX_COUNT + 5).forEach { repository.add("message $it") }
        assertEquals(QuickMessages.MAX_COUNT, repository.messages.value.size)
        assertEquals(QuickMessages.DEFAULTS, repository.messages.value.take(QuickMessages.DEFAULTS.size))
    }

    @Test
    fun `canAdd tells whether a text would be accepted`() {
        val existing = listOf("SOS", "OK")
        assertTrue(QuickMessages.canAdd(existing, "help"))
        assertFalse(QuickMessages.canAdd(existing, ""))
        assertFalse(QuickMessages.canAdd(existing, "  "))
        assertFalse(QuickMessages.canAdd(existing, " ok "))
        assertFalse(QuickMessages.canAdd(List(QuickMessages.MAX_COUNT) { "m$it" }, "new"))
    }
}
