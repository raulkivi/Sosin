package io.github.raulkivi.sosin.history

import kotlinx.coroutines.flow.StateFlow

enum class Direction { SENT, RECEIVED }

/** One message that was sent or received. */
data class HistoryEntry(
    val id: Long,
    val direction: Direction,
    val text: String,
    /** When it was sent or saved, in milliseconds since the epoch. */
    val timestampMs: Long,
)

/** The current time; replaced by a fixed clock in tests. */
fun interface WallClock {
    fun nowMs(): Long
}

/** The only part of the history that the Send and Receive screens need: saving a message. */
interface MessageRecorder {
    /**
     * Saves [text] with the current time and returns the id of the new entry, or null when the
     * text is blank and nothing was saved. If [replaces] is the id of an entry that still exists,
     * that entry is removed, so a growing message does not appear twice.
     */
    fun record(direction: Direction, text: String, replaces: Long? = null): Long?
}

/** The message history; implementations keep it across app restarts. */
interface HistoryRepository : MessageRecorder {
    /** Newest first. */
    val entries: StateFlow<List<HistoryEntry>>
    fun delete(id: Long)
    fun clear()

    /** Puts removed [entries] back where their time places them; used to undo a removal. */
    fun restore(entries: List<HistoryEntry>)
}

/** The one-tap preset messages; implementations keep them across app restarts. */
interface QuickMessageRepository {
    val messages: StateFlow<List<String>>
    fun add(text: String)
    fun remove(text: String)
}

/** Rules for quick messages. */
object QuickMessages {
    /** What a new installation offers. SOS is not among them: it has its own button on the Send screen. */
    val DEFAULTS = listOf("OK", "HELP", "TERE")
    const val MAX_COUNT = 12

    /** Whether [text] can be added to [existing]: not blank, not already there (ignoring case), and there is room. */
    fun canAdd(existing: List<String>, text: String): Boolean {
        val candidate = text.trim()
        return candidate.isNotEmpty() && existing.size < MAX_COUNT && existing.none { it.equals(candidate, ignoreCase = true) }
    }
}
