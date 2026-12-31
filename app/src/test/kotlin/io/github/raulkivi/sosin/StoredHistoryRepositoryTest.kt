package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.history.HistoryEntry
import io.github.raulkivi.sosin.history.StoredHistoryRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StoredHistoryRepositoryTest {
    private val storage = FakeTextStorage()
    private val clock = FakeClock()
    private fun repository(maxEntries: Int = 100) = StoredHistoryRepository(storage, clock, maxEntries)

    @Test
    fun `starts empty`() {
        assertEquals(emptyList<HistoryEntry>(), repository().entries.value)
    }

    @Test
    fun `records direction, text and the time of the clock, newest first`() {
        val repository = repository()
        clock.now = 1_000
        val first = repository.record(Direction.SENT, "sos")
        clock.now = 2_000
        val second = repository.record(Direction.RECEIVED, "TERE")

        assertNotEquals(first, second)
        assertEquals(
            listOf(
                HistoryEntry(second!!, Direction.RECEIVED, "TERE", 2_000),
                HistoryEntry(first!!, Direction.SENT, "sos", 1_000),
            ),
            repository.entries.value,
        )
    }

    @Test
    fun `text is trimmed and blank text is not stored`() {
        val repository = repository()
        assertNull(repository.record(Direction.SENT, "  \n "))
        repository.record(Direction.SENT, "  sos \n")
        assertEquals(listOf("sos"), repository.entries.value.map { it.text })
    }

    @Test
    fun `history survives a restart`() {
        repository().apply {
            record(Direction.SENT, "sos")
            clock.now = 5_000
            record(Direction.RECEIVED, "two\nlines")
        }
        val restarted = repository()
        assertEquals(listOf("two\nlines", "sos"), restarted.entries.value.map { it.text })
        assertEquals(listOf(5_000L, 1_000L), restarted.entries.value.map { it.timestampMs })
        assertEquals(listOf(Direction.RECEIVED, Direction.SENT), restarted.entries.value.map { it.direction })
    }

    @Test
    fun `ids stay unique after a restart`() {
        repository().record(Direction.SENT, "one")
        val restarted = repository()
        restarted.record(Direction.SENT, "two")
        assertEquals(2, restarted.entries.value.map { it.id }.toSet().size)
    }

    @Test
    fun `only the latest entries are kept`() {
        val repository = repository(maxEntries = 3)
        (1..5).forEach { repository.record(Direction.SENT, "m$it") }
        assertEquals(listOf("m5", "m4", "m3"), repository.entries.value.map { it.text })
        assertEquals(listOf("m5", "m4", "m3"), repository().entries.value.map { it.text })
    }

    @Test
    fun `an over-long stored history is cut when loaded`() {
        repository().apply { (1..5).forEach { record(Direction.SENT, "m$it") } }
        assertEquals(listOf("m5", "m4"), repository(maxEntries = 2).entries.value.map { it.text })
    }

    @Test
    fun `the default limit is 100 entries`() {
        val repository = StoredHistoryRepository(storage, clock)
        (1..130).forEach { repository.record(Direction.SENT, "m$it") }
        assertEquals(100, repository.entries.value.size)
        assertEquals("m130", repository.entries.value.first().text)
        assertEquals("m31", repository.entries.value.last().text)
    }

    @Test
    fun `replacing an entry puts the new text on top instead of the old entry`() {
        val repository = repository()
        val session = repository.record(Direction.RECEIVED, "SOS")
        repository.record(Direction.SENT, "ok")
        clock.now = 9_000
        val replaced = repository.record(Direction.RECEIVED, "SOS TERE", replaces = session)

        assertEquals(listOf("SOS TERE", "ok"), repository.entries.value.map { it.text })
        assertEquals(9_000L, repository.entries.value.first().timestampMs)
        assertNotEquals(session, replaced)
    }

    @Test
    fun `replacing an entry that was deleted simply adds the new one`() {
        val repository = repository()
        val session = repository.record(Direction.RECEIVED, "SOS")!!
        repository.delete(session)
        repository.record(Direction.RECEIVED, "SOS TERE", replaces = session)
        assertEquals(listOf("SOS TERE"), repository.entries.value.map { it.text })
    }

    @Test
    fun `delete removes one entry for good`() {
        val repository = repository()
        repository.record(Direction.SENT, "one")
        val two = repository.record(Direction.SENT, "two")!!
        repository.record(Direction.SENT, "three")
        repository.delete(two)
        repository.delete(12345) // unknown ids are ignored
        assertEquals(listOf("three", "one"), repository.entries.value.map { it.text })
        assertEquals(listOf("three", "one"), repository().entries.value.map { it.text })
    }

    @Test
    fun `clear removes everything for good`() {
        val repository = repository()
        repository.record(Direction.SENT, "one")
        repository.record(Direction.RECEIVED, "two")
        repository.clear()
        assertEquals(emptyList<HistoryEntry>(), repository.entries.value)
        assertEquals(emptyList<HistoryEntry>(), repository().entries.value)
    }

    @Test
    fun `unreadable storage gives an empty history`() {
        storage.content = "not a history"
        assertEquals(emptyList<HistoryEntry>(), repository().entries.value)
    }

    @Test
    fun `restore puts deleted entries back in their place with their own time`() {
        val repository = repository()
        clock.now = 1_000
        repository.record(Direction.SENT, "one")
        clock.now = 2_000
        val two = repository.record(Direction.RECEIVED, "two")!!
        clock.now = 3_000
        repository.record(Direction.SENT, "three")
        val deleted = repository.entries.value.first { it.id == two }

        repository.delete(two)
        repository.restore(listOf(deleted))

        assertEquals(listOf("three", "two", "one"), repository.entries.value.map { it.text })
        assertEquals(2_000, repository.entries.value[1].timestampMs)
        assertEquals(repository.entries.value, repository().entries.value) // stored
    }

    @Test
    fun `a restored entry gets a new id when its old one was taken meanwhile`() {
        val repository = repository()
        clock.now = 1_000
        val one = repository.record(Direction.SENT, "one")!!
        val deleted = repository.entries.value.single()
        repository.delete(one)
        clock.now = 2_000
        repository.record(Direction.SENT, "newer") // takes the freed id

        repository.restore(listOf(deleted))

        assertEquals(listOf("newer", "one"), repository.entries.value.map { it.text })
        assertEquals(2, repository.entries.value.map { it.id }.toSet().size)
    }

    @Test
    fun `restoring an entry that is still there changes nothing`() {
        val repository = repository()
        repository.record(Direction.SENT, "one")
        repository.restore(repository.entries.value)
        assertEquals(listOf("one"), repository.entries.value.map { it.text })
    }

    @Test
    fun `restore keeps to the size limit`() {
        val repository = repository(maxEntries = 2)
        clock.now = 1_000
        val old = repository.record(Direction.SENT, "old")!!
        val deleted = repository.entries.value.single()
        repository.delete(old)
        clock.now = 2_000
        repository.record(Direction.SENT, "a")
        clock.now = 3_000
        repository.record(Direction.SENT, "b")

        repository.restore(listOf(deleted))

        assertEquals(listOf("b", "a"), repository.entries.value.map { it.text })
    }
}
