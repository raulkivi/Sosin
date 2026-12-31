package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.settings.MorseSettings
import io.github.raulkivi.sosin.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeSettingsRepository(initial: MorseSettings = MorseSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: StateFlow<MorseSettings> = state
    override fun update(settings: MorseSettings) {
        state.value = settings
    }
}
