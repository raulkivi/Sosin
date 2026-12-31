package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.history.MessageRecorder
import io.github.raulkivi.sosin.history.TextStorage
import io.github.raulkivi.sosin.history.WallClock

/** Keeps the stored text in memory; a new repository on the same storage behaves like an app restart. */
class FakeTextStorage(var content: String? = null) : TextStorage {
    override fun read(): String? = content
    override fun write(text: String) {
        content = text
    }
}

/** A clock that only moves when the test says so. */
class FakeClock(var now: Long = 1_000) : WallClock {
    override fun nowMs(): Long = now
}

/** Remembers what the view models asked to be saved. */
class FakeMessageRecorder : MessageRecorder {
    data class Recorded(val id: Long, val direction: Direction, val text: String)

    /** What the history would contain, oldest first. */
    val recorded = mutableListOf<Recorded>()
    private var nextId = 1L

    override fun record(direction: Direction, text: String, replaces: Long?): Long? {
        if (text.isBlank()) return null
        recorded.removeAll { it.id == replaces }
        val id = nextId++
        recorded += Recorded(id, direction, text)
        return id
    }

    fun texts(direction: Direction) = recorded.filter { it.direction == direction }.map { it.text }
}
