package io.github.raulkivi.sosin.settings

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
    val settings: StateFlow<MorseSettings> = repository.settings

    fun onWpmChange(wpm: Int) = store(settings.value.copy(wpm = wpm))

    fun onToneHzChange(toneHz: Int) = store(settings.value.copy(toneHz = toneHz))

    fun resetToDefaults() = store(MorseSettings())

    private fun store(settings: MorseSettings) = repository.update(settings.normalized())
}
