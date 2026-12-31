package io.github.raulkivi.sosin.settings

import kotlinx.coroutines.flow.StateFlow

/** User-adjustable Morse signal parameters. */
data class MorseSettings(
    /** Sending speed in words per minute. */
    val wpm: Int = DEFAULT_WPM,
    /** Pitch of the beeps that are sent and listened for, in Hz. */
    val toneHz: Int = DEFAULT_TONE_HZ,
) {
    /** The same settings with every value brought into its supported range. */
    fun normalized(): MorseSettings = copy(
        wpm = wpm.coerceIn(WPM_RANGE),
        // Multiples of 100 Hz fall exactly on a bin of the 10 ms tone detector.
        toneHz = ((toneHz + TONE_HZ_STEP / 2) / TONE_HZ_STEP * TONE_HZ_STEP).coerceIn(TONE_HZ_RANGE),
    )

    companion object {
        const val DEFAULT_WPM = 10
        val WPM_RANGE = 5..20
        const val DEFAULT_TONE_HZ = 800
        val TONE_HZ_RANGE = 400..1200
        const val TONE_HZ_STEP = 100

        /** Every tone frequency that can be chosen; the microphone listens for all of them. */
        val TONE_FREQUENCIES: List<Int> = (TONE_HZ_RANGE step TONE_HZ_STEP).toList()
    }
}

/** Stores the settings; implementations keep them across app restarts. */
interface SettingsRepository {
    val settings: StateFlow<MorseSettings>
    fun update(settings: MorseSettings)
}
