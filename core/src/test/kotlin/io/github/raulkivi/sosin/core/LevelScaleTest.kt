package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Test

class LevelScaleTest {
    @Test
    fun `linear scale shows the level itself, limited to 0-1`() {
        assertEquals(0.25, LinearLevelScale.fraction(0.25), 1e-9)
        assertEquals(0.0, LinearLevelScale.fraction(-0.5), 1e-9)
        assertEquals(1.0, LinearLevelScale.fraction(3.0), 1e-9)
    }

    @Test
    fun `decibel scale spreads small amplitudes over the bar`() {
        val scale = DecibelLevelScale(floorDb = -60.0)
        assertEquals(1.0, scale.fraction(1.0), 1e-9) // 0 dB
        assertEquals(2.0 / 3, scale.fraction(0.1), 1e-9) // -20 dB
        assertEquals(1.0 / 3, scale.fraction(0.01), 1e-9) // -40 dB
        assertEquals(0.0, scale.fraction(0.001), 1e-9) // -60 dB
    }

    @Test
    fun `decibel scale is limited to 0-1`() {
        val scale = DecibelLevelScale(floorDb = -60.0)
        assertEquals(0.0, scale.fraction(0.0), 1e-9)
        assertEquals(0.0, scale.fraction(-1.0), 1e-9)
        assertEquals(0.0, scale.fraction(0.00001), 1e-9)
        assertEquals(1.0, scale.fraction(5.0), 1e-9)
    }
}
