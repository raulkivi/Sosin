package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.settings.MorseSettings
import io.github.raulkivi.sosin.settings.ToneScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneScaleTest {
    @Test
    fun `the ends of the slider are the ends of the range`() {
        assertEquals(400, ToneScale.toHz(0f))
        assertEquals(20_000, ToneScale.toHz(1f))
        assertEquals(0f, ToneScale.toPosition(400), 0.0001f)
        assertEquals(1f, ToneScale.toPosition(20_000), 0.0001f)
    }

    @Test
    fun `the scale is logarithmic so the usual low tones get half of the slider`() {
        assertEquals(2_800, ToneScale.toHz(0.5f)) // the geometric middle of 400 and 20 000, on a 100 Hz step
        assertTrue(ToneScale.toPosition(800) > 0.15f)
    }

    @Test
    fun `every position gives a supported frequency`() {
        for (i in 0..1000) assertTrue(ToneScale.toHz(i / 1000f) in MorseSettings.TONE_FREQUENCIES)
    }

    @Test
    fun `positions outside the slider are treated as its ends`() {
        assertEquals(400, ToneScale.toHz(-0.2f))
        assertEquals(20_000, ToneScale.toHz(1.5f))
    }

    @Test
    fun `a frequency keeps its value through the slider`() {
        for (hz in listOf(400, 500, 800, 1_200, 3_000, 10_000, 19_900, 20_000)) {
            assertEquals(hz, ToneScale.toHz(ToneScale.toPosition(hz)))
        }
    }

    @Test
    fun `the slider moves the same way as the frequency`() {
        val positions = MorseSettings.TONE_FREQUENCIES.map(ToneScale::toPosition)
        assertEquals(positions.sorted(), positions)
    }
}
