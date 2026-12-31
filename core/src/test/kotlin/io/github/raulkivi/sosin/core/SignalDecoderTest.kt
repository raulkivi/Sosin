package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SignalDecoderTest {
    private val decoder = SignalDecoder()
    private fun scheduled(morse: String, unitMs: Long) = SignalScheduler(MorseTiming(unitMs)).schedule(morse)

    @Test
    fun `decodes a clean schedule at any speed without knowing the unit`() {
        val morse = "... --- ... / .-- --- .-. -.. ..."
        assertEquals(morse, decoder.decode(scheduled(morse, 60)))
        assertEquals(morse, decoder.decode(scheduled(morse, 240)))
    }

    @Test
    fun `tolerates timing jitter`() {
        val morse = "-.-. --.- / -.. ."
        val jittered = scheduled(morse, 100).mapIndexed { i, s ->
            s.copy(durationMs = s.durationMs + listOf(-25L, 20L, -10L, 30L)[i % 4])
        }
        assertEquals(morse, decoder.decode(jittered))
    }

    @Test
    fun `ignores leading and trailing silence`() {
        val signals = listOf(Signal(false, 5000)) + scheduled(".-", 100) + Signal(false, 9000)
        assertEquals(".-", decoder.decode(signals))
    }

    @Test
    fun `merges glitches much shorter than a unit`() {
        val signals = listOf(
            Signal(true, 140), Signal(false, 10), Signal(true, 150), // one dash with a dropout
            Signal(false, 100),
            Signal(true, 100),
            Signal(false, 40), Signal(true, 8), Signal(false, 52), // spike inside a gap
            Signal(true, 100),
        )
        assertEquals("-..", decoder.decode(signals))
    }

    @Test
    fun `uses the fallback unit when all marks have the same length`() {
        val dashes = scheduled("- -", 100)
        assertEquals("- -", decoder.decode(dashes, fallbackUnitMs = 100))
        assertEquals(". .", decoder.decode(scheduled(". .", 100), fallbackUnitMs = 100))
    }

    @Test
    fun `without fallback compares equal marks against the gaps`() {
        assertEquals("--", decoder.decode(scheduled("--", 100)))
        assertEquals("..", decoder.decode(scheduled("..", 100)))
    }

    @Test
    fun `no marks decode to empty string`() {
        assertEquals("", decoder.decode(emptyList()))
        assertEquals("", decoder.decode(listOf(Signal(false, 1000))))
    }
}
