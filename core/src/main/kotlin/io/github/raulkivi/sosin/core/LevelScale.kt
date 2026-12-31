package io.github.raulkivi.sosin.core

import kotlin.math.log10

/** Maps a measured level to a position on a meter: 0 is the empty end, 1 the full end. */
fun interface LevelScale {
    fun fraction(level: Double): Double
}

/** For levels that already fill the 0..1 range evenly, such as brightness. */
object LinearLevelScale : LevelScale {
    override fun fraction(level: Double): Double = level.coerceIn(0.0, 1.0)
}

/**
 * Logarithmic scale for amplitudes (1.0 = full scale = 0 dB), which are mostly very small:
 * [floorDb] is the empty end of the meter and 0 dB the full end.
 */
class DecibelLevelScale(private val floorDb: Double = -70.0) : LevelScale {
    init {
        require(floorDb < 0) { "floorDb must be negative" }
    }

    override fun fraction(level: Double): Double {
        if (level <= 0) return 0.0
        return (1 - 20 * log10(level) / floorDb).coerceIn(0.0, 1.0)
    }
}
