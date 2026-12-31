package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.ui.MorseLetter
import io.github.raulkivi.sosin.ui.morseLetters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseMarksTest {
    @Test
    fun `no code gives no letters`() {
        assertTrue(morseLetters("").isEmpty())
        assertTrue(morseLetters("   ").isEmpty())
    }

    @Test
    fun `each letter keeps its dots and dashes`() {
        assertEquals(
            listOf(MorseLetter("-", false), MorseLetter(".", false), MorseLetter(".-.", false), MorseLetter(".", false)),
            morseLetters("- . .-. ."),
        )
    }

    @Test
    fun `the first letter of every later word is marked, so a wider gap can be drawn before it`() {
        assertEquals(
            listOf(MorseLetter("...", false), MorseLetter("---", false), MorseLetter("-", true), MorseLetter(".", false)),
            morseLetters("... --- / - ."),
        )
    }

    @Test
    fun `anything that is not a dot or a dash is left out`() {
        assertEquals(listOf(MorseLetter(".-", false)), morseLetters(".?-  x"))
    }
}
