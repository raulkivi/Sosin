package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.core.Alphabets
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.core.MorseTiming
import io.github.raulkivi.sosin.core.SignalScheduler
import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.receive.LevelSample
import io.github.raulkivi.sosin.receive.LevelSource
import io.github.raulkivi.sosin.receive.ReceiveSource
import io.github.raulkivi.sosin.receive.ReceiveViewModel
import io.github.raulkivi.sosin.receive.SignalMeter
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import io.github.raulkivi.sosin.core.GeoPosition

@OptIn(ExperimentalCoroutinesApi::class)
class ReceiveViewModelTest {
    private val codec = MorseCodec(Alphabets.internationalWithEstonian)
    private val microphoneLevels = MutableSharedFlow<LevelSample>()
    private val microphone = object : LevelSource {
        override fun levels(): Flow<LevelSample> = microphoneLevels
    }
    private val settings = FakeSettingsRepository()
    private val history = FakeMessageRecorder()
    private val vm by lazy { ReceiveViewModel(codec, microphone, settings.settings, history) }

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
    fun `a position in the received message is recognised`() = runTest {
        vm.start()
        assertEquals(null, vm.state.value.position)
        samplesFor("sos n59.4370 e24.7535").forEach { microphoneLevels.emit(it) }
        assertEquals("SOS N59.4370 E24.7535", vm.state.value.text)
        assertEquals(GeoPosition(59.437, 24.7535), vm.state.value.position)
        vm.clear()
        assertEquals(null, vm.state.value.position)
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

    @Test
    fun `signal meter shows microphone level and threshold on a decibel scale`() = runTest {
        vm.start()
        microphoneLevels.emit(LevelSample(0, 0.001))
        microphoneLevels.emit(LevelSample(100, 0.1))
        assertEquals(0.714f, vm.meter.value.level, 0.005f) // -20 dB on a bar that starts at -70 dB
        assertEquals(0.630f, vm.meter.value.threshold, 0.005f) // halfway between 0.001 and 0.1 is about -26 dB
    }

    @Test
    fun `signal meter shows camera brightness and threshold as they are`() = runTest {
        vm.selectSource(ReceiveSource.CAMERA)
        vm.start()
        vm.onCameraLevel(LevelSample(0, 0.2))
        vm.onCameraLevel(LevelSample(100, 0.6))
        assertEquals(0.6f, vm.meter.value.level, 1e-6f)
        assertEquals(0.4f, vm.meter.value.threshold, 1e-6f)
    }

    @Test
    fun `signal meter is refreshed at most every 30 ms`() = runTest {
        vm.selectSource(ReceiveSource.CAMERA)
        vm.start()
        vm.onCameraLevel(LevelSample(0, 0.2))
        vm.onCameraLevel(LevelSample(10, 0.6))
        vm.onCameraLevel(LevelSample(20, 0.7))
        assertEquals(0.2f, vm.meter.value.level, 1e-6f)
        vm.onCameraLevel(LevelSample(30, 0.8))
        assertEquals(0.8f, vm.meter.value.level, 1e-6f)
    }

    @Test
    fun `signal meter is emptied by stop, clear and switching source`() = runTest {
        vm.start()
        microphoneLevels.emit(LevelSample(0, 0.1))
        vm.stop()
        assertEquals(SignalMeter(), vm.meter.value)

        vm.start()
        microphoneLevels.emit(LevelSample(100, 0.1))
        vm.clear()
        assertEquals(SignalMeter(), vm.meter.value)

        microphoneLevels.emit(LevelSample(110, 0.1)) // the first sample after Clear is shown at once
        assertTrue(vm.meter.value.level > 0f)
        vm.selectSource(ReceiveSource.CAMERA)
        assertEquals(SignalMeter(), vm.meter.value)
    }

    @Test
    fun `shows the tone frequency the microphone has locked onto while listening`() = runTest {
        assertNull(vm.state.value.detectedToneHz)
        vm.start()
        microphoneLevels.emit(LevelSample(0, 0.0, frequencyHz = 800))
        assertEquals(800, vm.state.value.detectedToneHz)
        microphoneLevels.emit(LevelSample(10, 0.0, frequencyHz = 600))
        assertEquals(600, vm.state.value.detectedToneHz)
        vm.stop()
        assertNull(vm.state.value.detectedToneHz)
    }

    @Test
    fun `camera samples carry no tone frequency`() = runTest {
        vm.selectSource(ReceiveSource.CAMERA)
        vm.start()
        vm.onCameraLevel(LevelSample(0, 0.5))
        assertNull(vm.state.value.detectedToneHz)
    }

    private fun later(samples: List<LevelSample>, byMs: Long = 60_000) = samples.map { it.copy(timestampMs = it.timestampMs + byMs) }

    @Test
    fun `a received message is saved to the history when listening stops`() = runTest {
        vm.start()
        samplesFor("sos").forEach { microphoneLevels.emit(it) }
        assertEquals(emptyList<String>(), history.texts(Direction.RECEIVED))
        vm.stop()
        assertEquals(listOf("SOS"), history.texts(Direction.RECEIVED))
        assertEquals(emptyList<String>(), history.texts(Direction.SENT))
    }

    @Test
    fun `nothing is saved when nothing was received`() = runTest {
        vm.start()
        vm.stop()
        vm.clear()
        vm.selectSource(ReceiveSource.CAMERA)
        assertEquals(emptyList<String>(), history.texts(Direction.RECEIVED))
    }

    @Test
    fun `the same session is saved only once`() = runTest {
        vm.start()
        samplesFor("sos").forEach { microphoneLevels.emit(it) }
        vm.stop()
        vm.stop() // the app shell stops listening on every tab change
        vm.clear()
        vm.selectSource(ReceiveSource.CAMERA)
        assertEquals(listOf("SOS"), history.texts(Direction.RECEIVED))
    }

    @Test
    fun `a session that continues replaces its history entry`() = runTest {
        vm.start()
        samplesFor("sos").forEach { microphoneLevels.emit(it) }
        vm.stop()
        vm.start()
        later(samplesFor("tere")).forEach { microphoneLevels.emit(it) }
        vm.stop()
        assertEquals(listOf("SOS TERE"), history.texts(Direction.RECEIVED))
    }

    @Test
    fun `clear saves what was received and starts a new session`() = runTest {
        vm.start()
        samplesFor("sos").forEach { microphoneLevels.emit(it) }
        vm.clear()
        assertEquals(listOf("SOS"), history.texts(Direction.RECEIVED))

        later(samplesFor("sos")).forEach { microphoneLevels.emit(it) }
        vm.stop()
        assertEquals(listOf("SOS", "SOS"), history.texts(Direction.RECEIVED))
    }

    @Test
    fun `switching the source saves what was received`() = runTest {
        vm.start()
        samplesFor("tere").forEach { microphoneLevels.emit(it) }
        vm.selectSource(ReceiveSource.CAMERA)
        assertEquals(listOf("TERE"), history.texts(Direction.RECEIVED))

        vm.start()
        later(samplesFor("tere")).forEach { vm.onCameraLevel(it) }
        vm.selectSource(ReceiveSource.MICROPHONE)
        assertEquals(listOf("TERE", "TERE"), history.texts(Direction.RECEIVED))
    }
}
