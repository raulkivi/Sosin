package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun `a position is found in a received message`() {
        assertEquals(GeoPosition(59.437, 24.7535), LocationText.find("SOS N59.4370 E24.7535"))
        assertEquals(GeoPosition(-33.8688, -151.2093), LocationText.find("S33.8688 W151.2093 COME QUICKLY"))
    }

    @Test
    fun `what was formatted is found again`() {
        val position = GeoPosition(-0.5, 179.9999)
        assertEquals(position, LocationText.find(LocationText.format(position)))
    }

    @Test
    fun `small differences in how a person keys it are accepted`() {
        val expected = GeoPosition(59.4, 24.75)
        assertEquals(expected, LocationText.find("n59.4 e24.75")) // lower case, fewer decimals
        assertEquals(expected, LocationText.find("N59.4E24.75")) // no space
        assertEquals(expected, LocationText.find("N 59.4, E 24.75")) // spaces and a comma
        assertEquals(GeoPosition(59.0, 24.0), LocationText.find("N59 E24")) // whole degrees
    }

    @Test
    fun `text without a position gives nothing`() {
        assertNull(LocationText.find(""))
        assertNull(LocationText.find("SOS"))
        assertNull(LocationText.find("N59.4370")) // half a position
        assertNull(LocationText.find("E24.7535 N59.4370")) // wrong order
        assertNull(LocationText.find("MEET IN 5 MIN"))
    }

    @Test
    fun `numbers that are not on the globe are not a position`() {
        assertNull(LocationText.find("N95.0000 E24.0000"))
        assertNull(LocationText.find("N59.0000 E181.0000"))
    }

    @Test
    fun `of several positions the last one counts`() {
        assertEquals(GeoPosition(2.0, 2.0), LocationText.find("N1.0000 E1.0000 NOW N2.0000 E2.0000"))
    }

    @Test
    fun `a position inside a longer word or number is not picked out`() {
        assertNull(LocationText.find("N59.4370 E24.75356789012")) // digits run on
        assertNull(LocationText.find("SIGN59 E24"))
    }

    @Test
    fun `the map address holds only the numbers of the position`() {
        assertEquals("geo:59.4370,24.7535?q=59.4370,24.7535", LocationText.geoUri(GeoPosition(59.43696, 24.75353)))
        assertEquals("geo:-33.8688,-151.2093?q=-33.8688,-151.2093", LocationText.geoUri(GeoPosition(-33.86882, -151.20929)))
        assertEquals("geo:0.0000,0.0000?q=0.0000,0.0000", LocationText.geoUri(GeoPosition(-0.00001, 0.0)))
    }
}
