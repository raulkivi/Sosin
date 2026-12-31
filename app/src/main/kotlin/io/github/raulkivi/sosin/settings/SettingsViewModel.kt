package io.github.raulkivi.sosin.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.raulkivi.sosin.core.MorseTiming
import io.github.raulkivi.sosin.core.SignalScheduler
import io.github.raulkivi.sosin.send.MorseTransmitter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TestToneUiState(val playing: Boolean = false, val error: String? = null)

/** [tonePlayer] plays the test tone; it is the transmitter that also sends messages by sound. */
class SettingsViewModel(
    private val repository: SettingsRepository,
    private val tonePlayer: MorseTransmitter,
) : ViewModel() {
    val settings: StateFlow<MorseSettings> = repository.settings

    private val _testTone = MutableStateFlow(TestToneUiState())
    val testTone: StateFlow<TestToneUiState> = _testTone.asStateFlow()
    private var testToneJob: Job? = null

    fun onWpmChange(wpm: Int) = store(settings.value.copy(wpm = wpm))

    fun onToneHzChange(toneHz: Int) = store(settings.value.copy(toneHz = toneHz))

    fun resetToDefaults() = store(MorseSettings())

    /** Plays [TEST_PATTERN] at the configured speed; the player uses the configured frequency. */
    fun playTestTone() {
        if (_testTone.value.playing) return
        val signals = SignalScheduler(MorseTiming.fromWpm(settings.value.wpm)).schedule(TEST_PATTERN)
        _testTone.value = TestToneUiState(playing = true)
        testToneJob = viewModelScope.launch {
            val error = try {
                tonePlayer.transmit(signals)
                null
            } catch (e: CancellationException) {
                throw e // stopTestTone has already updated the state
            } catch (e: Exception) {
                e.message ?: e.javaClass.simpleName
            }
            _testTone.value = TestToneUiState(playing = false, error = error)
        }
    }

    fun stopTestTone() {
        testToneJob?.cancel()
        testToneJob = null
        _testTone.update { it.copy(playing = false) }
    }

    private fun store(settings: MorseSettings) = repository.update(settings.normalized())

    private companion object {
        /** The letter V, the traditional Morse test signal. */
        const val TEST_PATTERN = "...-"
    }
}
