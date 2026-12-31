package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.core.Alphabets
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.core.Signal
import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.send.Channel
import io.github.raulkivi.sosin.send.MorseTransmitter
import io.github.raulkivi.sosin.send.SendUiState
import io.github.raulkivi.sosin.send.SendViewModel
import io.github.raulkivi.sosin.settings.MorseSettings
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
class SendViewModelTest {
    private class FakeTransmitter(private val failure: Exception? = null) : MorseTransmitter {
        val transmissions = mutableListOf<List<Signal>>()
        var cancelled = false

        override suspend fun transmit(signals: List<Signal>) {
            failure?.let { throw it }
            transmissions += signals
            try {
                delay(signals.sumOf { it.durationMs })
            } catch (e: kotlinx.coroutines.CancellationException) {
                cancelled = true
                throw e
            }
        }
    }

    private val dispatcher = StandardTestDispatcher()
    private val torch = FakeTransmitter()
    private val sound = FakeTransmitter()
    private val vibration = FakeTransmitter()
    private val settings = FakeSettingsRepository()
    private val history = FakeMessageRecorder()
    private fun viewModel(transmitters: Map<Channel, MorseTransmitter> = mapOf(
        Channel.TORCH to torch, Channel.SOUND to sound, Channel.VIBRATION to vibration,
    )) = SendViewModel(MorseCodec(Alphabets.internationalWithEstonian), transmitters, settings.settings, history)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `typing shows the morse preview and unsupported characters`() {
        val vm = viewModel()
        vm.onTextChange("sos €")
        assertEquals("... --- ...", vm.state.value.morse)
        assertEquals(setOf('€'), vm.state.value.unsupported)
    }

    @Test
    fun `send transmits the schedule at the speed from settings on the selected channels only`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onTextChange("e t")
        settings.update(MorseSettings(wpm = 12)) // 100 ms unit
        vm.toggleChannel(Channel.SOUND) // on by default -> off
        vm.toggleChannel(Channel.VIBRATION) // off by default -> on
        vm.send()
        advanceUntilIdle()

        val expected = listOf(Signal(true, 100), Signal(false, 700), Signal(true, 300))
        assertEquals(listOf(expected), torch.transmissions)
        assertEquals(listOf(expected), vibration.transmissions)
        assertEquals(emptyList<List<Signal>>(), sound.transmissions)
    }

    @Test
    fun `sending flag is set while transmitting and cleared afterwards`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onTextChange("sos")
        vm.send()
        advanceTimeBy(500)
        assertTrue(vm.state.value.sending)
        advanceUntilIdle()
        assertFalse(vm.state.value.sending)
    }

    @Test
    fun `stop cancels the transmission`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onTextChange("sos sos sos")
        vm.send()
        advanceTimeBy(500)
        vm.stop()
        advanceUntilIdle()
        assertTrue(torch.cancelled)
        assertFalse(vm.state.value.sending)
    }

    @Test
    fun `does not send an empty message or without a channel`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.send()
        vm.onTextChange("sos")
        vm.toggleChannel(Channel.TORCH)
        vm.toggleChannel(Channel.SOUND)
        vm.send()
        advanceUntilIdle()
        assertFalse(vm.state.value.sending)
        assertEquals(emptyList<List<Signal>>(), torch.transmissions)
    }

    @Test
    fun `a failing transmitter is reported and ends the transmission`() = runTest(dispatcher) {
        val vm = viewModel(mapOf(Channel.TORCH to FakeTransmitter(IllegalStateException("no flash")), Channel.SOUND to sound))
        vm.onTextChange("sos")
        vm.send()
        advanceUntilIdle()
        assertFalse(vm.state.value.sending)
        assertEquals("no flash", vm.state.value.error)
    }

    @Test
    fun `a message is saved to the history as sent when its transmission starts`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onTextChange("sos sos sos")
        vm.send()
        assertEquals(listOf("sos sos sos"), history.texts(Direction.SENT))
        advanceTimeBy(500)
        vm.stop() // a stopped transmission was still sent
        advanceUntilIdle()
        assertEquals(listOf("sos sos sos"), history.texts(Direction.SENT))
        assertEquals(emptyList<String>(), history.texts(Direction.RECEIVED))
    }

    @Test
    fun `every transmission is saved, also of the same text`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onTextChange("e")
        vm.send()
        advanceUntilIdle()
        vm.send()
        advanceUntilIdle()
        assertEquals(listOf("e", "e"), history.texts(Direction.SENT))
    }

    @Test
    fun `nothing is saved when nothing can be sent`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.send() // empty
        vm.onTextChange("€") // no Morse code at all
        vm.send()
        vm.onTextChange("sos")
        vm.send()
        vm.send() // already sending
        advanceUntilIdle()
        assertEquals(listOf("sos"), history.texts(Direction.SENT))
    }

    @Test
    fun `a message longer than the limit is cut so it cannot exhaust memory when sent`() {
        val vm = viewModel()
        vm.onTextChange("e".repeat(SendUiState.MAX_MESSAGE_LENGTH + 50))
        assertEquals(SendUiState.MAX_MESSAGE_LENGTH, vm.state.value.text.length)
        assertEquals(SendUiState.MAX_MESSAGE_LENGTH, vm.state.value.morse.count { it == '.' })
    }

    @Test
    fun `a message at the limit is kept whole`() {
        val vm = viewModel()
        val text = "e".repeat(SendUiState.MAX_MESSAGE_LENGTH)
        vm.onTextChange(text)
        assertEquals(text, vm.state.value.text)
    }
}
