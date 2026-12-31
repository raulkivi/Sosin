package io.github.raulkivi.sosin.core

/** Strength of the Morse tone in one audio block and the frequency it was measured at. */
data class ToneLevel(val level: Double, val frequency: Double)

/**
 * Measures every candidate tone frequency in each block of 16-bit PCM and reports the level of
 * the one that carries the signal, as chosen by a [ToneFrequencyTracker].
 * It starts on [initialFrequency], which is measured even when it is not among [frequencies].
 */
class ToneAnalyzer(
    private val sampleRate: Int,
    frequencies: List<Double>,
    initialFrequency: Double,
) {
    private val frequencies = (frequencies + initialFrequency).distinct()
    private val amplitudes = DoubleArray(this.frequencies.size)
    private val tracker = ToneFrequencyTracker(this.frequencies.size, this.frequencies.indexOf(initialFrequency))

    /** The frequency currently locked onto. */
    val frequency: Double get() = frequencies[tracker.lockedIndex]

    /**
     * Analyses the first [count] samples of [block].
     * @return the level of the tracked tone a few blocks earlier (see [ToneFrequencyTracker]),
     *   or null for the first few blocks.
     */
    fun analyze(block: ShortArray, count: Int): ToneLevel? {
        for (i in frequencies.indices) amplitudes[i] = Goertzel.amplitude(block, count, sampleRate, frequencies[i])
        return tracker.accept(amplitudes)?.let { ToneLevel(it, frequency) }
    }
}
