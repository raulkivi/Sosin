package io.github.raulkivi.sosin.settings

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Keeps the settings in the app's private preferences file. */
class SharedPreferencesSettingsRepository(private val preferences: SharedPreferences) : SettingsRepository {
    private val state = MutableStateFlow(
        MorseSettings(
            wpm = preferences.getInt(KEY_WPM, MorseSettings.DEFAULT_WPM),
            toneHz = preferences.getInt(KEY_TONE_HZ, MorseSettings.DEFAULT_TONE_HZ),
        ).normalized(),
    )
    override val settings: StateFlow<MorseSettings> = state.asStateFlow()

    override fun update(settings: MorseSettings) {
        val normalized = settings.normalized()
        state.value = normalized
        preferences.edit()
            .putInt(KEY_WPM, normalized.wpm)
            .putInt(KEY_TONE_HZ, normalized.toneHz)
            .apply()
    }

    private companion object {
        const val KEY_WPM = "wpm"
        const val KEY_TONE_HZ = "tone_hz"
    }
}
