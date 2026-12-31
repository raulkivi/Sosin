package io.github.raulkivi.sosin.receive

/**
 * The most recent signal levels, for drawing them as a row of bars.
 * Keeps at most [capacity] levels and drops the oldest.
 */
class LevelHistory(private val capacity: Int) {
    /** One level, 0..1, and whether it was above the on/off threshold at that moment. */
    data class Bar(val level: Float, val signal: Boolean)

    private val recent = ArrayDeque<Bar>(capacity)

    fun add(level: Float, threshold: Float) {
        if (recent.size == capacity) recent.removeFirst()
        recent.addLast(Bar(level.coerceIn(0f, 1f), level > threshold))
    }

    /** Oldest first. */
    fun bars(): List<Bar> = recent.toList()

    fun clear() = recent.clear()
}
