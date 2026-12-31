package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class AudioTest {
    private val rate = 44100

    private fun sine(freq: Double, amplitude: Double, samples: Int) =
        ShortArray(samples) { (sin(2 * PI * freq * it / rate) * amplitude * Short.MAX_VALUE).toInt().toShort() }

    @Test
    fun `goertzel measures the amplitude of the target tone`() {
        assertEquals(0.5, Goertzel.amplitude(sine(800.0, 0.5, 441), 441, rate, 800.0), 0.02)
    }

    @Test
    fun `goertzel rejects other frequencies and silence`() {
        assertTrue(Goertzel.amplitude(sine(2000.0, 0.5, 441), 441, rate, 800.0) < 0.02)
        assertEquals(0.0, Goertzel.amplitude(ShortArray(441), 441, rate, 800.0), 1e-9)
    }

    @Test
    fun `synthesizer renders tone for marks and silence for gaps`() {
        val pcm = ToneSynthesizer(rate, 800.0).synthesize(
            listOf(Signal(true, 100), Signal(false, 100), Signal(true, 300)),
        )
        assertEquals(rate / 2, pcm.size)
        fun level(fromMs: Int) = Goertzel.amplitude(pcm.copyOfRange(fromMs * rate / 1000, fromMs * rate / 1000 + 441), 441, rate, 800.0)
        assertTrue(level(40) > 0.5)
        assertEquals(0.0, level(140), 1e-9)
        assertTrue(level(300) > 0.5)
    }
}
