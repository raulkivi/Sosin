package io.github.raulkivi.sosin.core

/** A stretch of time during which the carrier (light, tone, vibration) is on or off. */
data class Signal(val on: Boolean, val durationMs: Long)

/** Standard Morse timing expressed in units: dot 1, dash 3, gaps 1 / 3 / 7. */
data class MorseTiming(val unitMs: Long) {
    init {
        require(unitMs > 0) { "unitMs must be positive" }
    }

    val dotMs get() = unitMs
    val dashMs get() = 3 * unitMs
    val symbolGapMs get() = unitMs
    val letterGapMs get() = 3 * unitMs
    val wordGapMs get() = 7 * unitMs

    companion object {
        /** The reference word PARIS is 50 units long, hence 1200 ms / wpm per unit. */
        fun fromWpm(wpm: Int): MorseTiming = MorseTiming(1200L / wpm)
    }
}

/** Turns written Morse into the on/off schedule a transmitter plays. */
class SignalScheduler(private val timing: MorseTiming) {
    fun schedule(morse: String): List<Signal> {
        val signals = mutableListOf<Signal>()
        val words = morse.split('/').map { it.trim().split(' ').filter(String::isNotEmpty) }.filter { it.isNotEmpty() }
        words.forEachIndexed { wordIndex, letters ->
            if (wordIndex > 0) signals += Signal(false, timing.wordGapMs)
            letters.forEachIndexed { letterIndex, letter ->
                if (letterIndex > 0) signals += Signal(false, timing.letterGapMs)
                letter.forEachIndexed { symbolIndex, symbol ->
                    if (symbolIndex > 0) signals += Signal(false, timing.symbolGapMs)
                    signals += Signal(true, if (symbol == '-') timing.dashMs else timing.dotMs)
                }
            }
        }
        return signals
    }
}
