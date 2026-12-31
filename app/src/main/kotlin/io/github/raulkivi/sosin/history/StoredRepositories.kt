package io.github.raulkivi.sosin.history

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A place that keeps one piece of text across app restarts. */
interface TextStorage {
    /** The stored text, or null when nothing was ever stored. */
    fun read(): String?
    fun write(text: String)
}

/** Keeps the latest [maxEntries] messages in [storage], in the format of [HistoryCodec]. */
class StoredHistoryRepository(
    private val storage: TextStorage,
    private val clock: WallClock,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) : HistoryRepository {
    private val state = MutableStateFlow(HistoryCodec.decodeEntries(storage.read().orEmpty()).take(maxEntries))
    override val entries: StateFlow<List<HistoryEntry>> = state.asStateFlow()

    @Synchronized
    override fun record(direction: Direction, text: String, replaces: Long?): Long? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val id = (state.value.maxOfOrNull { it.id } ?: 0) + 1
        val entry = HistoryEntry(id, direction, trimmed, clock.nowMs())
        store((listOf(entry) + state.value.filterNot { it.id == replaces }).take(maxEntries))
        return id
    }

    @Synchronized
    override fun delete(id: Long) = store(state.value.filterNot { it.id == id })

    @Synchronized
    override fun clear() = store(emptyList())

    @Synchronized
    override fun restore(entries: List<HistoryEntry>) {
        var current = state.value
        for (entry in entries) {
            if (entry in current) continue
            // The id may have been given to a newer message since the entry was removed.
            val id = if (current.any { it.id == entry.id }) current.maxOf { it.id } + 1 else entry.id
            current = current + entry.copy(id = id)
        }
        store(current.sortedWith(compareByDescending<HistoryEntry> { it.timestampMs }.thenByDescending { it.id }).take(maxEntries))
    }

    private fun store(entries: List<HistoryEntry>) {
        if (entries == state.value) return
        state.value = entries
        storage.write(HistoryCodec.encodeEntries(entries))
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 100
    }
}

/** Keeps the quick messages in [storage]; until something is stored they are [QuickMessages.DEFAULTS]. */
class StoredQuickMessageRepository(private val storage: TextStorage) : QuickMessageRepository {
    private val state = MutableStateFlow(
        storage.read()?.let(HistoryCodec::decodeMessages)?.take(QuickMessages.MAX_COUNT) ?: QuickMessages.DEFAULTS,
    )
    override val messages: StateFlow<List<String>> = state.asStateFlow()

    @Synchronized
    override fun add(text: String) {
        if (QuickMessages.canAdd(state.value, text)) store(state.value + text.trim())
    }

    @Synchronized
    override fun remove(text: String) {
        if (text in state.value) store(state.value - text)
    }

    private fun store(messages: List<String>) {
        state.value = messages
        storage.write(HistoryCodec.encodeMessages(messages))
    }
}
