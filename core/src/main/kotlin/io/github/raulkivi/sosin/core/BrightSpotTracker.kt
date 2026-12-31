package io.github.raulkivi.sosin.core

/** The brightness (0..1) of the tracked light at a point in time. */
data class LevelReading(val timestampMs: Long, val level: Double)

/**
 * Finds a flashing light in a picture that has been divided into cells and reports its brightness.
 *
 * The flashing cells are those whose brightness changed most during the last [windowMs]:
 * every cell whose change is at least [activeFraction] of the largest one. The level is the
 * brightest of them, so the light may sit on a cell border or drift into a neighbouring cell.
 * Steady lights, however bright, are ignored.
 *
 * Nothing is reported until some cell has changed by at least [minVariation]. At that moment the
 * history of the found cells is reported at once, so the receiver also gets the dark level from
 * before the first flash. Once found, the spot is kept while the light is silent.
 */
class BrightSpotTracker(
    private val windowMs: Long = 3_000,
    private val minVariation: Double = 0.1,
    private val activeFraction: Double = 0.5,
) {
    private class Frame(val timestampMs: Long, val cells: DoubleArray)

    private val window = ArrayDeque<Frame>()
    private var active = intArrayOf()

    /** Index of the cell that flashes most, or null while no flashing light has been found. */
    var spotCell: Int? = null
        private set

    /**
     * Takes the brightness (0..1) of every cell of one frame; [cells] may be reused by the caller.
     * Returns the readings this frame adds: none before a light is found, the recent history when
     * it is found, one per frame afterwards.
     */
    fun accept(timestampMs: Long, cells: DoubleArray): List<LevelReading> {
        if (window.isNotEmpty() && window.first().cells.size != cells.size) reset()
        window.addLast(Frame(timestampMs, cells.copyOf()))
        while (window.first().timestampMs < timestampMs - windowMs) window.removeFirst()

        val wasFound = active.isNotEmpty()
        val variation = variations(cells.size)
        val strongest = variation.indices.maxByOrNull { variation[it] } ?: return emptyList()
        if (variation[strongest] >= minVariation) {
            val limit = variation[strongest] * activeFraction
            active = variation.indices.filter { variation[it] >= limit }.toIntArray()
            spotCell = strongest
        }
        return when {
            active.isEmpty() -> emptyList()
            wasFound -> listOf(reading(window.last()))
            else -> window.map(::reading)
        }
    }

    fun reset() {
        window.clear()
        active = intArrayOf()
        spotCell = null
    }

    /** How much each cell's brightness changed within the window. */
    private fun variations(cellCount: Int): DoubleArray {
        val low = DoubleArray(cellCount) { Double.MAX_VALUE }
        val high = DoubleArray(cellCount) { -Double.MAX_VALUE }
        for (frame in window) {
            for (i in 0 until cellCount) {
                val level = frame.cells[i]
                if (level < low[i]) low[i] = level
                if (level > high[i]) high[i] = level
            }
        }
        return DoubleArray(cellCount) { high[it] - low[it] }
    }

    private fun reading(frame: Frame) = LevelReading(frame.timestampMs, active.maxOf { frame.cells[it] })
}
