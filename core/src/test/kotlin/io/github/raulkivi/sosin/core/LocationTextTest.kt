package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LocationTextTest {
    @Test
    fun `a position is written as hemisphere letters and decimal degrees`() {
        assertEquals("N59.4370 E24.7535", LocationText.format(GeoPosition(59.43696, 24.75353)))
    }

    @Test
    fun `south and west are letters, not minus signs`() {
        assertEquals("S33.8688 W151.2093", LocationText.format(GeoPosition(-33.86882, -151.20929)))
    }

    @Test
    fun `the equator and the prime meridian count as north and east`() {
        assertEquals("N0.0000 E0.0000", LocationText.format(GeoPosition(0.0, 0.0)))
        assertEquals("N0.0000 E0.0000", LocationText.format(GeoPosition(-0.00001, -0.00001)))
    }

    @Test
    fun `four decimals are kept, rounded`() {
        assertEquals("N10.0000 E9.9999", LocationText.format(GeoPosition(9.99996, 9.99994)))
    }

    @Test
    fun `the decimal separator is a point whatever the language of the phone`() {
        val before = java.util.Locale.getDefault()
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("et-EE")) // Estonian writes 59,4370
        try {
            assertEquals("N59.4370 E24.7535", LocationText.format(GeoPosition(59.43696, 24.75353)))
        } finally {
            java.util.Locale.setDefault(before)
        }
    }

    @Test
    fun `every character of a position has a Morse code`() {
        val codec = MorseCodec(Alphabets.internationalWithEstonian)
        val text = LocationText.format(GeoPosition(-59.43696, -124.75353))
        assertEquals(emptySet<Char>(), codec.unsupported(text))
        assertEquals(text, codec.decode(codec.encode(text)))
    }

    @Test
    fun `a position outside the globe is refused`() {
        assertThrows(IllegalArgumentException::class.java) { GeoPosition(90.1, 0.0) }
        assertThrows(IllegalArgumentException::class.java) { GeoPosition(0.0, -180.1) }
        assertThrows(IllegalArgumentException::class.java) { GeoPosition(Double.NaN, 0.0) }
    }
}
