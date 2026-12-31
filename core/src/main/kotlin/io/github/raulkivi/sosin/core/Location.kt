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

    /**
     * The position written in [text], or null when there is none. Of several, the last one counts.
     * Reads what [format] writes and what a person might key instead: lower case, fewer or no decimals,
     * a comma or no space between the two parts.
     */
    fun find(text: String): GeoPosition? = PATTERN.findAll(text).mapNotNull { match ->
        val (northSouth, latitude, eastWest, longitude) = match.destructured
        val lat = latitude.toDouble() * if (northSouth.equals("S", ignoreCase = true)) -1 else 1
        val lon = longitude.toDouble() * if (eastWest.equals("W", ignoreCase = true)) -1 else 1
        if (lat in -90.0..90.0 && lon in -180.0..180.0) GeoPosition(lat, lon) else null
    }.lastOrNull()

    /**
     * The address that opens [position] in a map app (a `geo:` URI with a marker at the position).
     * It is built from the numbers only, never from received text.
     */
    fun geoUri(position: GeoPosition): String {
        val point = signed(position.latitude) + "," + signed(position.longitude)
        return "geo:$point?q=$point"
    }

    private fun signed(degrees: Double) = part(degrees, positive = "", negative = "-")

    /** Rounds first, so that a value that rounds to zero is not written as south or west. */
    private fun part(degrees: Double, positive: Any, negative: Any): String {
        val scaled = (degrees * SCALE).roundToLong()
        val whole = abs(scaled) / SCALE
        val fraction = (abs(scaled) % SCALE).toString().padStart(4, '0')
        return "${if (scaled < 0) negative else positive}$whole.$fraction"
    }

    /** N or S, degrees, E or W, degrees; not in the middle of a word and not followed by more digits. */
    private val PATTERN = Regex(
        """(?<![A-Za-z0-9])([NS])\s?(\d{1,2}(?:\.\d{1,7})?)\s*,?\s*([EW])\s?(\d{1,3}(?:\.\d{1,7})?)(?![\d.])""",
        RegexOption.IGNORE_CASE,
    )
}
