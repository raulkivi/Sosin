package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MorseCodecTest {
    private val codec = MorseCodec(Alphabets.internationalWithEstonian)

    @Test
    fun `encodes letters separated by spaces`() {
        assertEquals("... --- ...", codec.encode("SOS"))
    }

    @Test
    fun `encoding is case insensitive`() {
        assertEquals(codec.encode("SOS"), codec.encode("sos"))
    }

    @Test
    fun `separates words with a slash`() {
        assertEquals(".... .. / - . .-. .", codec.encode("hi tere"))
    }

    @Test
    fun `collapses repeated whitespace and trims`() {
        assertEquals(". / .", codec.encode("  e \n  e "))
    }

    @Test
    fun `encodes digits and punctuation`() {
        assertEquals(".---- ..--- ..--..", codec.encode("12?"))
    }

    @Test
    fun `encodes Estonian letters`() {
        assertEquals(".-.- ---. ..-- ---. ---- --..-", codec.encode("äöüõšž"))
    }

    @Test
    fun `skips unsupported characters and reports them`() {
        assertEquals(".- -...", codec.encode("a€b"))
        assertEquals(setOf('€', '~'), codec.unsupported("a€b ~"))
    }

    @Test
    fun `decodes morse back to upper case text`() {
        assertEquals("SOS", codec.decode("... --- ..."))
        assertEquals("HI TERE", codec.decode(".... .. / - . .-. ."))
    }

    @Test
    fun `decodes Estonian letters preferring the international reading of shared codes`() {
        assertEquals("ÄÖÜŠŽ", codec.decode(".-.- ---. ..-- ---- --..-"))
    }

    @Test
    fun `decodes unknown codes as question mark`() {
        assertEquals("E?E", codec.decode(". ........ ."))
    }

    @Test
    fun `decoding tolerates surplus whitespace and empty input`() {
        assertEquals("E E", codec.decode("  .   /  . "))
        assertEquals("", codec.decode("   "))
    }

    @Test
    fun `international alphabet alone does not know Estonian letters`() {
        assertEquals("", MorseCodec(Alphabets.international).encode("ä"))
    }

    @Test
    fun `round trips every international character`() {
        val text = "THE QUICK BROWN FOX JUMPS OVER THE LAZY DOG 0123456789 .,?'!/()&:;=+-_\"$@"
        assertEquals(text, codec.decode(codec.encode(text)))
    }
}
