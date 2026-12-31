package io.github.raulkivi.sosin.core

/**
 * Converts a stream of measured levels (brightness, tone amplitude) into on/off [Signal]s.
 *
 * The on/off threshold adapts to the lowest and highest level seen during the last
 * [windowMs], so it works in a dark room as well as in daylight. A carrier is only
 * recognised when the highest level exceeds the lowest by both [minContrastRatio]
 * and [minAbsoluteRange]; anything less is treated as noise.
 */
class EdgeDetector(
    private val windowMs: Long = 10_000,
    private val minContrastRatio: Double = 2.0,
    private val minAbsoluteRange: Double = 0.0,
    private val hysteresis: Double = 0.1,
    /** Completed signals kept; older ones are dropped so that memory and decoding time stay bounded. */
    private val maxSignals: Int = DEFAULT_MAX_SIGNALS,
) {
    private class Sample(val timestampMs: Long, val level: Double)

    private val window = ArrayDeque<Sample>()
    private val completed = ArrayDeque<Signal>()
    private var lastEdgeMs: Long? = null

    var isOn: Boolean = false
        private set

    /** The most recent level. */
    var level: Double = 0.0
        private set

    /**
     * The level that currently separates on from off (the middle of the hysteresis band). While no
     * carrier is recognised, it is the level a signal has to exceed to be recognised as one.
     */
    var threshold: Double = 0.0
        private set

    fun accept(timestampMs: Long, level: Double) {
        if (lastEdgeMs == null) lastEdgeMs = timestampMs
        window.addLast(Sample(timestampMs, level))
        while (window.first().timestampMs < timestampMs - windowMs) window.removeFirst()

        val low = window.minOf { it.level }
        val high = window.maxOf { it.level }
        val carrierPresent = carrierPresent(low, high)
        this.level = level
        threshold = if (carrierPresent) low + (high - low) * 0.5 else maxOf(minContrastRatio * low, low + minAbsoluteRange)
        val on = carrierPresent && level > low + (high - low) * (0.5 + if (isOn) -hysteresis else hysteresis)
        if (on != isOn) {
            completed.addLast(Signal(isOn, timestampMs - lastEdgeMs!!))
            while (completed.size > maxSignals) completed.removeFirst()
            lastEdgeMs = timestampMs
            isOn = on
        }
    }

    /** All signals so far, the last one being the signal still in progress at [nowMs]. */
    fun signals(nowMs: Long): List<Signal> {
        val start = lastEdgeMs ?: return emptyList()
        val current = nowMs - start
        return if (current > 0) completed + Signal(isOn, current) else completed.toList()
    }

    fun reset() {
        window.clear()
        completed.clear()
        lastEdgeMs = null
        isOn = false
        level = 0.0
        threshold = 0.0
    }

    private fun carrierPresent(low: Double, high: Double): Boolean {
        val range = high - low
        return range > 0 && range >= minAbsoluteRange && high >= minContrastRatio * low
    }

    companion object {
        /** Roughly 250 characters of Morse. */
        const val DEFAULT_MAX_SIGNALS = 2_000
    }
}
