package io.github.raulkivi.sosin.core

import kotlin.math.abs
import kotlin.math.roundToLong

/** A point on the globe in decimal degrees; south and west are negative. */
data class GeoPosition(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude must be between -90 and 90" }
        require(longitude in -180.0..180.0) { "longitude must be between -180 and 180" }
    }
}

/**
 * Writes a position as text that is short in Morse and unambiguous when read back:
 * hemisphere letter and decimal degrees, for example `N59.4370 E24.7535`.
 * Four decimals are about 11 metres, which is as exact as a phone's position is.
 */
object LocationText {
    private const val SCALE = 10_000L

    fun format(position: GeoPosition): String =
        part(position.latitude, 'N', 'S') + " " + part(position.longitude, 'E', 'W')

    /** Rounds first, so that a value that rounds to zero is not written as south or west. */
    private fun part(degrees: Double, positive: Char, negative: Char): String {
        val scaled = (degrees * SCALE).roundToLong()
        val whole = abs(scaled) / SCALE
        val fraction = (abs(scaled) % SCALE).toString().padStart(4, '0')
        return "${if (scaled < 0) negative else positive}$whole.$fraction"
    }
}
