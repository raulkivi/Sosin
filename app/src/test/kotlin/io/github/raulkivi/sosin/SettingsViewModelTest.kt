package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.core.Signal
import io.github.raulkivi.sosin.send.MorseTransmitter
import io.github.raulkivi.sosin.settings.MorseSettings
import io.github.raulkivi.sosin.settings.SettingsViewModel
import io.github.raulkivi.sosin.settings.TestToneUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    /** Stands in for the speaker: records what it was asked to play and takes as long as the real one. */
    private class FakeTonePlayer(private val failure: Exception? = null) : MorseTransmitter {
        val played = mutableListOf<List<Signal>>()
        var cancelled = false

        override suspend fun transmit(signals: List<Signal>) {
            failure?.let { throw it }
            played += signals
            try {
                delay(signals.sumOf { it.durationMs })
            } catch (e: CancellationException) {
                cancelled = true
                throw e
            }
        }
    }

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeSettingsRepository()
    private val tonePlayer = FakeTonePlayer()
    private val vm = SettingsViewModel(repository, tonePlayer)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `defaults are 10 words per minute and 800 Hz`() {
        assertEquals(MorseSettings(wpm = 10, toneHz = 800), vm.settings.value)
    }

    @Test
    fun `shows what the repository holds`() {
        val stored = FakeSettingsRepository(MorseSettings(wpm = 15, toneHz = 600))
        assertEquals(MorseSettings(15, 600), SettingsViewModel(stored, tonePlayer).settings.value)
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
        vm.onToneHzChange(50_000)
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

    @Test
    fun `the supported tone frequencies are every step of the range`() {
        assertEquals((400..20_000 step 100).toList(), MorseSettings.TONE_FREQUENCIES)
    }

    @Test
    fun `the highest tone is the 20 kHz a phone can play and record`() {
        assertEquals(20_000, MorseSettings.TONE_HZ_RANGE.last)
        vm.onToneHzChange(20_000)
        assertEquals(20_000, repository.settings.value.toneHz)
    }

    @Test
    fun `test tone plays the letter V at the configured speed`() = runTest(dispatcher) {
        vm.onWpmChange(12) // 100 ms unit
        vm.playTestTone()
        advanceUntilIdle()
        val expected = listOf(
            Signal(true, 100), Signal(false, 100), Signal(true, 100), Signal(false, 100),
            Signal(true, 100), Signal(false, 100), Signal(true, 300),
        )
        assertEquals(listOf(expected), tonePlayer.played)
    }

    @Test
    fun `test tone is marked as playing until it ends`() = runTest(dispatcher) {
        assertEquals(TestToneUiState(), vm.testTone.value)
        vm.playTestTone()
        assertTrue(vm.testTone.value.playing)
        advanceTimeBy(500)
        assertTrue(vm.testTone.value.playing)
        advanceUntilIdle()
        assertFalse(vm.testTone.value.playing)
    }

    @Test
    fun `test tone is not started twice`() = runTest(dispatcher) {
        vm.playTestTone()
        advanceTimeBy(100)
        vm.playTestTone()
        advanceUntilIdle()
        assertEquals(1, tonePlayer.played.size)
    }

    @Test
    fun `stopping cancels the test tone`() = runTest(dispatcher) {
        vm.playTestTone()
        advanceTimeBy(100)
        vm.stopTestTone()
        advanceUntilIdle()
        assertTrue(tonePlayer.cancelled)
        assertFalse(vm.testTone.value.playing)
    }

    @Test
    fun `test tone can be played again after it ended`() = runTest(dispatcher) {
        vm.playTestTone()
        advanceUntilIdle()
        vm.playTestTone()
        advanceUntilIdle()
        assertEquals(2, tonePlayer.played.size)
    }

    @Test
    fun `a speaker failure is reported and cleared by the next attempt`() = runTest(dispatcher) {
        val failing = SettingsViewModel(repository, FakeTonePlayer(IllegalStateException("no speaker")))
        failing.playTestTone()
        advanceUntilIdle()
        assertEquals(TestToneUiState(playing = false, error = "no speaker"), failing.testTone.value)

        failing.playTestTone()
        assertEquals(TestToneUiState(playing = true), failing.testTone.value)
        advanceUntilIdle()
    }
}
