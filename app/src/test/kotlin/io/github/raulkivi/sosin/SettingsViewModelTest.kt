package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.settings.MorseSettings
import io.github.raulkivi.sosin.settings.SettingsViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsViewModelTest {
    private val repository = FakeSettingsRepository()
    private val vm = SettingsViewModel(repository)

    @Test
    fun `defaults are 10 words per minute and 800 Hz`() {
        assertEquals(MorseSettings(wpm = 10, toneHz = 800), vm.settings.value)
    }

    @Test
    fun `shows what the repository holds`() {
        val stored = FakeSettingsRepository(MorseSettings(wpm = 15, toneHz = 600))
        assertEquals(MorseSettings(15, 600), SettingsViewModel(stored).settings.value)
    }

    @Test
    fun `changing speed stores it`() {
        vm.onWpmChange(18)
        assertEquals(18, repository.settings.value.wpm)
        assertEquals(800, repository.settings.value.toneHz)
    }

    @Test
    fun `speed is limited to the supported range`() {
        vm.onWpmChange(99)
        assertEquals(MorseSettings.WPM_RANGE.last, repository.settings.value.wpm)
        vm.onWpmChange(0)
        assertEquals(MorseSettings.WPM_RANGE.first, repository.settings.value.wpm)
    }

    @Test
    fun `changing frequency stores it rounded to 100 Hz steps`() {
        vm.onToneHzChange(660)
        assertEquals(700, repository.settings.value.toneHz)
        assertEquals(10, repository.settings.value.wpm)
    }

    @Test
    fun `frequency is limited to the supported range`() {
        vm.onToneHzChange(5000)
        assertEquals(MorseSettings.TONE_HZ_RANGE.last, repository.settings.value.toneHz)
        vm.onToneHzChange(10)
        assertEquals(MorseSettings.TONE_HZ_RANGE.first, repository.settings.value.toneHz)
    }

    @Test
    fun `reset restores the defaults`() {
        vm.onWpmChange(20)
        vm.onToneHzChange(1200)
        vm.resetToDefaults()
        assertEquals(MorseSettings(), repository.settings.value)
    }
}
