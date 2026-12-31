package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.history.HistoryCodec
import io.github.raulkivi.sosin.history.HistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryCodecTest {
    @Test
    fun `entries survive a round trip`() {
        val entries = listOf(
            HistoryEntry(2, Direction.RECEIVED, "TERE", 2_000),
            HistoryEntry(1, Direction.SENT, "sos", 1_000),
        )
        assertEquals(entries, HistoryCodec.decodeEntries(HistoryCodec.encodeEntries(entries)))
    }

    @Test
    fun `one entry is one line`() {
        val entry = HistoryEntry(7, Direction.SENT, "line one\nline two\ttabbed \\ back\r", 5)
        val stored = HistoryCodec.encodeEntries(listOf(entry))
        assertEquals(1, stored.lines().size)
        assertEquals(listOf(entry), HistoryCodec.decodeEntries(stored))
    }

    @Test
    fun `text that looks like an escape sequence is kept literally`() {
        val entry = HistoryEntry(1, Direction.SENT, "a\\nb", 5)
        assertEquals(listOf(entry), HistoryCodec.decodeEntries(HistoryCodec.encodeEntries(listOf(entry))))
    }

    @Test
    fun `nothing stored means no entries`() {
        assertEquals(emptyList<HistoryEntry>(), HistoryCodec.decodeEntries(""))
        assertEquals("", HistoryCodec.encodeEntries(emptyList()))
    }

    @Test
    fun `damaged lines are skipped and the rest is kept`() {
        val good = HistoryEntry(3, Direction.RECEIVED, "OK", 30)
        val stored = listOf(
            "garbage",
            "x\tSENT\t10\thello",
            "1\tSIDEWAYS\t10\thello",
            "2\tSENT\tlater\thello",
            "4\tSENT\t40\t",
            HistoryCodec.encodeEntries(listOf(good)),
        ).joinToString("\n")
        assertEquals(listOf(good), HistoryCodec.decodeEntries(stored))
    }

    @Test
    fun `quick messages survive a round trip`() {
        val messages = listOf("SOS", "two\nlines", "tab\there")
        val stored = HistoryCodec.encodeMessages(messages)
        assertEquals(3, stored.lines().size)
        assertEquals(messages, HistoryCodec.decodeMessages(stored))
        assertEquals(emptyList<String>(), HistoryCodec.decodeMessages(HistoryCodec.encodeMessages(emptyList())))
    }
}
