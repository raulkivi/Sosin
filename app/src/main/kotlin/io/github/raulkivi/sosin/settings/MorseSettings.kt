package io.github.raulkivi.sosin.settings

import kotlinx.coroutines.flow.StateFlow
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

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

        /**
         * From the lowest tone a phone speaker plays usefully to the highest one the audio system can carry:
         * sound is played and recorded at 44 100 samples per second, which cannot represent anything above
         * 22 050 Hz, and phone speakers and human hearing end at about 20 000 Hz.
         */
        val TONE_HZ_RANGE = 400..20_000
        const val TONE_HZ_STEP = 100

        /** Every tone frequency that can be chosen; the microphone listens for all of them. */
        val TONE_FREQUENCIES: List<Int> = (TONE_HZ_RANGE step TONE_HZ_STEP).toList()
    }
}

/**
 * Places the tone frequencies on a slider logarithmically, the way pitch is heard: every doubling of the
 * frequency takes the same length, so the usual low tones are not squeezed into the first few percent.
 * A position is a fraction of the slider from 0 (lowest tone) to 1 (highest).
 */
object ToneScale {
    private val low = MorseSettings.TONE_HZ_RANGE.first.toDouble()
    private val high = MorseSettings.TONE_HZ_RANGE.last.toDouble()

    fun toHz(position: Float): Int {
        val hz = low * (high / low).pow(position.toDouble().coerceIn(0.0, 1.0))
        return MorseSettings(toneHz = hz.roundToInt()).normalized().toneHz
    }

    fun toPosition(hz: Int): Float =
        (ln(hz.coerceIn(MorseSettings.TONE_HZ_RANGE) / low) / ln(high / low)).toFloat()
}

/** Stores the settings; implementations keep them across app restarts. */
interface SettingsRepository {
    val settings: StateFlow<MorseSettings>
    fun update(settings: MorseSettings)
}
