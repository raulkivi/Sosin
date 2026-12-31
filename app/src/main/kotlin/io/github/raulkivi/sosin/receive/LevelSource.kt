package io.github.raulkivi.sosin.receive

import kotlinx.coroutines.flow.Flow

/**
 * One measurement of signal strength (0..1) at a point in time.
 * [frequencyHz] is the tone frequency the level was measured at, for sources that listen for a tone.
 */
data class LevelSample(val timestampMs: Long, val level: Double, val frequencyHz: Int? = null)

/** A sensor that measures how strongly the Morse carrier is present. */
fun interface LevelSource {
    fun levels(): Flow<LevelSample>
}
