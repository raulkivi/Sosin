package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.core.Alphabets
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.core.MorseTiming
import io.github.raulkivi.sosin.core.SignalScheduler
import io.github.raulkivi.sosin.receive.LevelSample
import io.github.raulkivi.sosin.receive.LevelSource
import io.github.raulkivi.sosin.receive.ReceiveSource
import io.github.raulkivi.sosin.receive.ReceiveViewModel
import io.github.raulkivi.sosin.settings.MorseSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
class ReceiveViewModelTest {
    private val codec = MorseCodec(Alphabets.internationalWithEstonian)
    private val microphoneLevels = MutableSharedFlow<LevelSample>()
    private val microphone = object : LevelSource {
        override fun levels(): Flow<LevelSample> = microphoneLevels
    }
    private val settings = FakeSettingsRepository()
    private val vm by lazy { ReceiveViewModel(codec, microphone, settings.settings) }

    /** Level samples every 10 ms for [text] sent at [wpm], surrounded by silence. */
    private fun samplesFor(text: String, wpm: Int = 12): List<LevelSample> {
        val samples = mutableListOf<LevelSample>()
        var t = 0L
        fun add(level: Double, durationMs: Long) = repeat((durationMs / 10).toInt()) {
            samples += LevelSample(t, level)
            t += 10
        }
        add(0.0, 500)
        SignalScheduler(MorseTiming.fromWpm(wpm)).schedule(codec.encode(text)).forEach { add(if (it.on) 0.8 else 0.0, it.durationMs) }
        add(0.0, 1000)
        return samples
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `decodes microphone levels while listening`() = runTest {
        vm.start()
        assertTrue(vm.state.value.listening)
        samplesFor("sos").forEach { microphoneLevels.emit(it) }
        assertEquals("... --- ...", vm.state.value.morse)
        assertEquals("SOS", vm.state.value.text)
    }

    @Test
    fun `stop ends listening and ignores later levels`() = runTest {
        vm.start()
        vm.stop()
        samplesFor("sos").forEach { microphoneLevels.emit(it) }
        assertFalse(vm.state.value.listening)
        assertEquals("", vm.state.value.text)
        assertEquals(0, microphoneLevels.subscriptionCount.value)
    }

    @Test
    fun `camera source decodes levels pushed by the camera and leaves the microphone alone`() = runTest {
        vm.selectSource(ReceiveSource.CAMERA)
        vm.start()
        assertEquals(0, microphoneLevels.subscriptionCount.value)
        samplesFor("tere").forEach { vm.onCameraLevel(it) }
        assertEquals("TERE", vm.state.value.text)
    }

    @Test
    fun `camera source decodes a light that is only a little brighter than its background`() = runTest {
        vm.selectSource(ReceiveSource.CAMERA)
        vm.start()
        samplesFor("tere").forEach { vm.onCameraLevel(it.copy(level = if (it.level > 0) 0.62 else 0.5)) }
        assertEquals("TERE", vm.state.value.text)
    }

    @Test
    fun `camera source treats brightness changes smaller than the tracker reports as noise`() = runTest {
        vm.selectSource(ReceiveSource.CAMERA)
        vm.start()
        samplesFor("tere").forEach { vm.onCameraLevel(it.copy(level = if (it.level > 0) 0.26 else 0.2)) }
        assertEquals("", vm.state.value.text)
        assertFalse(vm.state.value.signalOn)
    }

    @Test
    fun `camera levels are ignored unless listening on the camera`() = runTest {
        samplesFor("sos").forEach { vm.onCameraLevel(it) }
        vm.start() // microphone
        samplesFor("sos").forEach { vm.onCameraLevel(it) }
        assertEquals("", vm.state.value.text)
    }

    @Test
    fun `clear and switching source discard what was received`() = runTest {
        vm.start()
        samplesFor("sos").forEach { microphoneLevels.emit(it) }
        vm.clear()
        assertEquals("", vm.state.value.text)

        samplesFor("sos").map { it.copy(timestampMs = it.timestampMs + 60_000) }.forEach { microphoneLevels.emit(it) }
        assertEquals("SOS", vm.state.value.text)
        vm.selectSource(ReceiveSource.CAMERA)
        assertEquals("", vm.state.value.text)
        assertFalse(vm.state.value.listening)
    }

    @Test
    fun `speed from settings tells dots from dashes when all marks are equally long`() = runTest {
        settings.update(MorseSettings(wpm = 20))
        vm.start()
        samplesFor("t t", wpm = 20).forEach { microphoneLevels.emit(it) }
        assertEquals("T T", vm.state.value.text)

        vm.clear()
        settings.update(MorseSettings(wpm = 6))
        samplesFor("t t", wpm = 20).map { it.copy(timestampMs = it.timestampMs + 60_000) }.forEach { microphoneLevels.emit(it) }
        assertEquals("EE", vm.state.value.text) // read as dots, so the gap is only a letter gap
    }
}
