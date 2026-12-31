package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class ToneAnalyzerTest {
    private val rate = 44100
    private val block = 441
    private val frequencies = (400..1200 step 100).map { it.toDouble() }

    private fun sine(freq: Double, amplitude: Double) =
        ShortArray(block) { (sin(2 * PI * freq * it / rate) * amplitude * Short.MAX_VALUE).toInt().toShort() }

    @Test
    fun `starts on the configured frequency`() {
        val analyzer = ToneAnalyzer(rate, frequencies, initialFrequency = 800.0)
        assertEquals(800.0, analyzer.frequency, 0.0)
        assertNull(analyzer.analyze(ShortArray(block), block))
    }

    @Test
    fun `measures the configured tone`() {
        val analyzer = ToneAnalyzer(rate, frequencies, initialFrequency = 800.0)
        val levels = List(20) { analyzer.analyze(sine(800.0, 0.5), block) }.filterNotNull()
        assertEquals(ToneLevel(0.5, 800.0).frequency, levels.last().frequency, 0.0)
        assertEquals(0.5, levels.last().level, 0.02)
    }

    @Test
    fun `finds a tone at another supported frequency`() {
        val analyzer = ToneAnalyzer(rate, frequencies, initialFrequency = 800.0)
        val levels = List(20) { analyzer.analyze(sine(500.0, 0.2), block) }.filterNotNull()
        assertEquals(500.0, analyzer.frequency, 0.0)
        assertEquals(500.0, levels.last().frequency, 0.0)
        assertEquals(0.2, levels.last().level, 0.02)
    }

    @Test
    fun `finds high tones up to 20 kHz among all supported frequencies`() {
        val all = (400..20_000 step 100).map { it.toDouble() }
        for (tone in listOf(5_000.0, 15_000.0, 20_000.0)) {
            val analyzer = ToneAnalyzer(rate, all, initialFrequency = 800.0)
            val levels = List(20) { analyzer.analyze(sine(tone, 0.3), block) }.filterNotNull()
            assertEquals(tone, analyzer.frequency, 0.0)
            assertEquals(0.3, levels.last().level, 0.02)
        }
    }

    @Test
    fun `a configured frequency outside the list is measured as well`() {
        val analyzer = ToneAnalyzer(rate, listOf(400.0, 500.0), initialFrequency = 1500.0)
        val levels = List(20) { analyzer.analyze(sine(1500.0, 0.4), block) }.filterNotNull()
        assertEquals(1500.0, levels.last().frequency, 0.0)
        assertEquals(0.4, levels.last().level, 0.02)
    }
}
