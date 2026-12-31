package io.github.raulkivi.sosin.core

import kotlin.math.min

/**
 * Chooses which of several measured tone frequencies carries the Morse signal.
 *
 * Every audio block the caller passes the amplitude of each candidate frequency. A frequency
 * *stands out* in a block when it is the strongest one, reaches [minAmplitude] and is at least
 * [dominanceRatio] times the median of all candidates. The tracker starts locked on the
 * configured frequency and moves to another one only when that one stood out for [switchBlocks]
 * blocks in a row and the locked frequency is not in the middle of a message: every block in which
 * the locked frequency stood out protects the lock for [holdFactor] further blocks, up to [holdBlocks].
 *
 * Levels are reported [switchBlocks] blocks late, so that the beginning of the tone that caused
 * a switch is reported at the new frequency and no part of the first mark is lost.
 */
class ToneFrequencyTracker(
    frequencyCount: Int,
    initialIndex: Int,
    private val switchBlocks: Int = 4,
    private val holdBlocks: Int = 300,
    private val holdFactor: Int = 10,
    private val minAmplitude: Double = 0.003,
    private val dominanceRatio: Double = 4.0,
) {
    init {
        require(initialIndex in 0 until frequencyCount) { "initialIndex must be one of the frequencies" }
        require(switchBlocks > 0) { "switchBlocks must be positive" }
    }

    /** Index of the frequency whose level is being reported. */
    var lockedIndex: Int = initialIndex
        private set

    private val history = Array(switchBlocks + 1) { DoubleArray(frequencyCount) }
    private val sorted = DoubleArray(frequencyCount)
    private var accepted = 0L
    private var challenger = NONE
    private var challengerBlocks = 0
    private var lockedSignalBlocks = 0
    private var blocksSinceLockedSignal = 0

    /**
     * Takes the amplitudes of one block, one per frequency.
     * @return the amplitude of the locked frequency [switchBlocks] blocks ago, or null while
     *   fewer blocks than that have been seen.
     */
    fun accept(amplitudes: DoubleArray): Double? {
        amplitudes.copyInto(history[slot()])
        accepted++
        track(outstanding(amplitudes))
        return if (accepted < history.size) null else history[slot()][lockedIndex]
    }

    /** The slot to write next, which is also the oldest one once the history is full. */
    private fun slot() = (accepted % history.size).toInt()

    private fun track(outstanding: Int) {
        if (outstanding == lockedIndex) {
            lockedSignalBlocks = min(lockedSignalBlocks + 1, holdBlocks)
            blocksSinceLockedSignal = 0
            challenger = NONE
            return
        }
        blocksSinceLockedSignal = min(blocksSinceLockedSignal + 1, holdBlocks + 1)
        if (outstanding == NONE) {
            challenger = NONE
            return
        }
        challengerBlocks = if (outstanding == challenger) challengerBlocks + 1 else 1
        challenger = outstanding
        val hold = min(holdBlocks, holdFactor * lockedSignalBlocks)
        if (challengerBlocks >= switchBlocks && blocksSinceLockedSignal > hold) {
            lockedIndex = challenger
            lockedSignalBlocks = challengerBlocks
            blocksSinceLockedSignal = 0
            challenger = NONE
        }
    }

    /** Index of the frequency that stands out in this block, or [NONE]. */
    private fun outstanding(amplitudes: DoubleArray): Int {
        var strongest = 0
        for (i in amplitudes.indices) if (amplitudes[i] > amplitudes[strongest]) strongest = i
        amplitudes.copyInto(sorted)
        sorted.sort()
        val median = sorted[(sorted.size - 1) / 2]
        val peak = amplitudes[strongest]
        return if (peak >= minAmplitude && peak >= dominanceRatio * median) strongest else NONE
    }

    private companion object {
        const val NONE = -1
    }
}
