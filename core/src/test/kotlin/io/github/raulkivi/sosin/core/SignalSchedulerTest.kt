package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SignalSchedulerTest {
    private val scheduler = SignalScheduler(MorseTiming(unitMs = 100))

    @Test
    fun `timing derives unit from words per minute using PARIS standard`() {
        assertEquals(100, MorseTiming.fromWpm(12).unitMs)
        assertEquals(60, MorseTiming.fromWpm(20).unitMs)
    }

    @Test
    fun `dot is one unit and dash three with one unit gaps inside a letter`() {
        assertEquals(
            listOf(Signal(true, 100), Signal(false, 100), Signal(true, 300)),
            scheduler.schedule(".-"),
        )
    }

    @Test
    fun `letters are separated by three units and words by seven`() {
        assertEquals(
            listOf(
                Signal(true, 100), Signal(false, 300),
                Signal(true, 300), Signal(false, 700),
                Signal(true, 100),
            ),
            scheduler.schedule(". - / ."),
        )
    }

    @Test
    fun `empty morse gives empty schedule`() {
        assertEquals(emptyList<Signal>(), scheduler.schedule(""))
    }
}
