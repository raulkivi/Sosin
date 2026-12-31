package io.github.raulkivi.sosin.core

import kotlin.math.sqrt

/**
 * Turns measured on/off durations back into written Morse.
 * The sender's speed is not needed: the unit length is estimated from the signals themselves.
 */
class SignalDecoder {

    /**
     * @param fallbackUnitMs expected unit length, used only when every mark has the same
     *   length and the signals alone cannot tell dots from dashes.
     */
    fun decode(signals: List<Signal>, fallbackUnitMs: Long? = null): String {
        val cleaned = removeGlitches(signals.dropWhile { !it.on })
        val unit = estimateUnit(cleaned, fallbackUnitMs) ?: return ""
        val morse = StringBuilder()
        for (signal in cleaned) {
            val units = signal.durationMs / unit
            when {
                signal.on -> morse.append(if (units >= DASH_THRESHOLD) '-' else '.')
                units >= WORD_GAP_THRESHOLD -> morse.append(MorseCodec.WORD_SEPARATOR)
                units >= LETTER_GAP_THRESHOLD -> morse.append(MorseCodec.LETTER_SEPARATOR)
            }
        }
        return morse.toString().trimEnd(' ', '/')
    }

    /** Absorbs dropouts and spikes that are far too short to be a symbol into the preceding signal. */
    private fun removeGlitches(signals: List<Signal>): List<Signal> {
        val marks = signals.filter { it.on }.map { it.durationMs }.sorted()
        if (marks.isEmpty()) return emptyList()
        val threshold = marks[marks.size / 2] * GLITCH_FRACTION
        val result = mutableListOf<Signal>()
        for (signal in signals) {
            val last = result.lastOrNull()
            when {
                last == null -> if (signal.durationMs >= threshold) result += signal
                signal.durationMs < threshold || last.on == signal.on ->
                    result[result.lastIndex] = last.copy(durationMs = last.durationMs + signal.durationMs)
                else -> result += signal
            }
        }
        return result
    }

    private fun estimateUnit(signals: List<Signal>, fallbackUnitMs: Long?): Double? {
        val marks = signals.filter { it.on }.map { it.durationMs.toDouble() }
        if (marks.isEmpty()) return null
        val shortest = marks.min()
        val longest = marks.max()
        if (longest >= 2 * shortest) {
            // Dots and dashes are both present: the unit is the average dot.
            val split = sqrt(shortest * longest)
            return marks.filter { it < split }.average()
        }
        // Only one kind of mark: decide whether they are all dots or all dashes.
        val mean = marks.average()
        val reference = fallbackUnitMs?.toDouble()
            ?: signals.drop(1).dropLast(1).filter { !it.on }.minOfOrNull { it.durationMs.toDouble() }
        return if (reference != null && mean >= 2 * reference) mean / 3 else mean
    }

    private companion object {
        const val DASH_THRESHOLD = 2.0
        const val LETTER_GAP_THRESHOLD = 2.0
        const val WORD_GAP_THRESHOLD = 5.0
        const val GLITCH_FRACTION = 0.25
    }
}
