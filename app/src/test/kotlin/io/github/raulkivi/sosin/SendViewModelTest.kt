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
import kotlinx.coroutines.test.runCurrent
import io.github.raulkivi.sosin.send.LocationProblem
import io.github.raulkivi.sosin.location.LocationSource
import io.github.raulkivi.sosin.core.GeoPosition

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
    )) = SendViewModel(MorseCodec(Alphabets.internationalWithEstonian), transmitters, settings.settings, history, location)

    /** Answers when the test lets it, with [position]. */
    private class FakeLocation : LocationSource {
        var position: GeoPosition? = GeoPosition(59.43696, 24.75353)
        var failure: Exception? = null
        var delayMs = 0L
        var requests = 0

        override suspend fun current(): GeoPosition? {
            requests++
            delay(delayMs)
            failure?.let { throw it }
            return position
        }
    }

    private val location = FakeLocation()

    @Test
    fun `adding the location puts the position into an empty message`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.addLocation()
        advanceUntilIdle()
        assertEquals("N59.4370 E24.7535", vm.state.value.text)
        assertEquals(false, vm.state.value.locating)
        assertEquals(null, vm.state.value.locationProblem)
        assertEquals(true, vm.state.value.canSend)
    }

    @Test
    fun `the location is added after what is already written`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onTextChange("sos ")
        vm.addLocation()
        advanceUntilIdle()
        assertEquals("sos N59.4370 E24.7535", vm.state.value.text)
    }

    @Test
    fun `while the position is being found the state says so and a second request is ignored`() = runTest(dispatcher) {
        location.delayMs = 5_000
        val vm = viewModel()
        vm.addLocation()
        runCurrent()
        assertEquals(true, vm.state.value.locating)
        vm.addLocation()
        advanceUntilIdle()
        assertEquals(1, location.requests)
        assertEquals("N59.4370 E24.7535", vm.state.value.text)
    }

    @Test
    fun `no position is reported as a problem and the message is left alone`() = runTest(dispatcher) {
        location.position = null
        val vm = viewModel()
        vm.onTextChange("sos")
        vm.addLocation()
        advanceUntilIdle()
        assertEquals("sos", vm.state.value.text)
        assertEquals(LocationProblem.UNAVAILABLE, vm.state.value.locationProblem)
        assertEquals(false, vm.state.value.locating)
    }

    @Test
    fun `a failing location service is reported as a problem`() = runTest(dispatcher) {
        location.failure = SecurityException("no permission")
        val vm = viewModel()
        vm.addLocation()
        advanceUntilIdle()
        assertEquals(LocationProblem.UNAVAILABLE, vm.state.value.locationProblem)
    }

    @Test
    fun `waiting for a position gives up after the time limit`() = runTest(dispatcher) {
        location.delayMs = SendViewModel.LOCATION_TIMEOUT_MS + 1
        val vm = viewModel()
        vm.addLocation()
        advanceUntilIdle()
        assertEquals(LocationProblem.UNAVAILABLE, vm.state.value.locationProblem)
        assertEquals("", vm.state.value.text)
    }

    @Test
    fun `the location is not added when it does not fit, rather than cutting it`() = runTest(dispatcher) {
        val vm = viewModel()
        val long = "e".repeat(SendUiState.MAX_MESSAGE_LENGTH - 5)
        vm.onTextChange(long)
        vm.addLocation()
        advanceUntilIdle()
        assertEquals(long, vm.state.value.text)
        assertEquals(LocationProblem.NO_ROOM, vm.state.value.locationProblem)
    }

    @Test
    fun `a reported problem goes away when the message is edited or the location is asked again`() = runTest(dispatcher) {
        location.position = null
        val vm = viewModel()
        vm.addLocation()
        advanceUntilIdle()
        vm.onTextChange("x")
        assertEquals(null, vm.state.value.locationProblem)

        vm.addLocation()
        advanceUntilIdle()
        location.position = GeoPosition(1.0, 2.0)
        vm.addLocation()
        advanceUntilIdle()
        assertEquals(null, vm.state.value.locationProblem)
        assertEquals("x N1.0000 E2.0000", vm.state.value.text)
    }

    @Test
    fun `stop also stops looking for the position`() = runTest(dispatcher) {
        location.delayMs = 5_000
        val vm = viewModel()
        vm.addLocation()
        runCurrent()
        vm.stop()
        advanceUntilIdle()
        assertEquals(false, vm.state.value.locating)
        assertEquals("", vm.state.value.text)
    }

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

    @Test
    fun `sos is sent at once on the chosen channels, also with an empty message`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.sendSos()
        runCurrent()
        assertTrue(vm.state.value.sending)
        assertEquals(1, torch.transmissions.size)
        assertEquals(1, sound.transmissions.size)
        assertEquals(0, vibration.transmissions.size)
        assertEquals("", vm.state.value.text)
        vm.stop()
    }

    @Test
    fun `sos repeats with a pause until it is stopped`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.sendSos()
        runCurrent()
        val round = torch.transmissions.first().sumOf { it.durationMs }
        advanceTimeBy(round + 1)
        assertEquals("the next round waits for the pause", 1, torch.transmissions.size)
        advanceTimeBy(3 * (round + SendViewModel.SOS_PAUSE_MS))
        assertTrue(torch.transmissions.size >= 3)
        assertEquals(torch.transmissions.first(), torch.transmissions.last())
        assertTrue(vm.state.value.sending)

        vm.stop()
        advanceUntilIdle()
        assertFalse(vm.state.value.sending)
        val sent = torch.transmissions.size
        advanceTimeBy(60_000)
        assertEquals("nothing more is sent after stop", sent, torch.transmissions.size)
    }

    @Test
    fun `sos is saved in the history once, however often it repeats`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.sendSos()
        advanceTimeBy(60_000)
        vm.stop()
        advanceUntilIdle()
        assertEquals(listOf("SOS"), history.texts(Direction.SENT))
    }

    @Test
    fun `sos without a chosen channel goes out by flashlight and sound`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.toggleChannel(Channel.TORCH)
        vm.toggleChannel(Channel.SOUND)
        vm.sendSos()
        runCurrent()
        assertEquals(1, torch.transmissions.size)
        assertEquals(1, sound.transmissions.size)
        vm.stop()
    }

    @Test
    fun `sos leaves the written message as it is and does not start during a transmission`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onTextChange("tere")
        vm.send()
        runCurrent()
        vm.sendSos()
        runCurrent()
        assertEquals(1, torch.transmissions.size)
        assertEquals("tere", vm.state.value.text)
        vm.stop()
    }
}
