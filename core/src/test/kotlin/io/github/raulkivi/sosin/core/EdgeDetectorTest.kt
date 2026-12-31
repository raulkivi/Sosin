package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeDetectorTest {
    /** Feeds a level every 10 ms; each pair is (level, duration in ms). */
    private fun EdgeDetector.feed(vararg segments: Pair<Double, Long>): Long {
        var t = 0L
        for ((level, duration) in segments) {
            repeat((duration / 10).toInt()) {
                accept(t, level)
                t += 10
            }
        }
        return t
    }

    @Test
    fun `turns level changes into on and off signals`() {
        val detector = EdgeDetector()
        val end = detector.feed(0.01 to 500, 0.8 to 100, 0.01 to 100, 0.8 to 300, 0.01 to 200)
        assertEquals(
            listOf(
                Signal(false, 500), Signal(true, 100), Signal(false, 100),
                Signal(true, 300), Signal(false, 200),
            ),
            detector.signals(end),
        )
    }

    @Test
    fun `adapts the threshold to ambient level`() {
        val detector = EdgeDetector(minContrastRatio = 1.2, minAbsoluteRange = 0.05)
        val end = detector.feed(0.50 to 300, 0.70 to 100, 0.50 to 100)
        assertEquals(listOf(Signal(false, 300), Signal(true, 100), Signal(false, 100)), detector.signals(end))
    }

    @Test
    fun `noise below the contrast requirements stays off`() {
        val detector = EdgeDetector(minContrastRatio = 2.0, minAbsoluteRange = 0.05)
        var t = 0L
        repeat(200) { i ->
            detector.accept(t, if (i % 2 == 0) 0.001 else 0.02)
            t += 10
        }
        assertEquals(listOf(Signal(false, 2000)), detector.signals(t))
        assertFalse(detector.isOn)
    }

    @Test
    fun `hysteresis keeps state on small wobble around the threshold`() {
        val detector = EdgeDetector()
        val end = detector.feed(0.0 to 200, 1.0 to 100, 0.55 to 50, 1.0 to 50, 0.0 to 100)
        assertEquals(listOf(Signal(false, 200), Signal(true, 200), Signal(false, 100)), detector.signals(end))
    }

    @Test
    fun `reports whether a mark is in progress and can be reset`() {
        val detector = EdgeDetector()
        val end = detector.feed(0.0 to 100, 1.0 to 50)
        assertTrue(detector.isOn)
        assertEquals(listOf(Signal(false, 100), Signal(true, 50)), detector.signals(end))
        detector.reset()
        assertFalse(detector.isOn)
        assertEquals(emptyList<Signal>(), detector.signals(end))
    }

    @Test
    fun `reports the latest level and the threshold halfway between the lowest and highest level`() {
        val detector = EdgeDetector()
        detector.feed(0.2 to 100, 0.8 to 100, 0.3 to 10)
        assertEquals(0.3, detector.level, 1e-9)
        assertEquals(0.5, detector.threshold, 1e-9)
    }

    @Test
    fun `without a carrier the threshold is the level a signal has to exceed`() {
        val quiet = EdgeDetector(minContrastRatio = 3.0, minAbsoluteRange = 0.01)
        quiet.feed(0.001 to 100, 0.002 to 100)
        assertEquals(0.011, quiet.threshold, 1e-9) // the absolute requirement decides

        val noisy = EdgeDetector(minContrastRatio = 3.0, minAbsoluteRange = 0.01)
        noisy.feed(0.05 to 100, 0.08 to 100)
        assertEquals(0.15, noisy.threshold, 1e-9) // the ratio decides: noise raises the bar
        assertFalse(noisy.isOn)
    }

    @Test
    fun `a level above the reported threshold is recognised as a signal`() {
        val detector = EdgeDetector(minContrastRatio = 3.0, minAbsoluteRange = 0.01)
        val end = detector.feed(0.05 to 100)
        detector.accept(end, detector.threshold + 0.001)
        assertTrue(detector.isOn)
    }

    @Test
    fun `reset clears level and threshold`() {
        val detector = EdgeDetector()
        detector.feed(0.2 to 100, 0.8 to 100)
        detector.reset()
        assertEquals(0.0, detector.level, 0.0)
        assertEquals(0.0, detector.threshold, 0.0)
    }

    @Test
    fun `keeps only the most recent signals so an endless transmission cannot exhaust memory`() {
        val detector = EdgeDetector(maxSignals = 6)
        var t = 0L
        repeat(50) { i ->
            val level = if (i % 2 == 0) 0.0 else 1.0
            repeat(10 + i) { detector.accept(t, level); t += 10 } // every signal is 10 ms longer than the one before
        }
        val signals = detector.signals(t)
        assertEquals(7, signals.size) // six completed signals and the one in progress
        assertEquals(Signal(true, 590), signals.last())
        assertEquals(Signal(true, 530), signals.first())
    }

    @Test
    fun `the default limit is far above an ordinary message`() {
        val detector = EdgeDetector()
        var t = 0L
        repeat(1000) { i -> repeat(5) { detector.accept(t, if (i % 2 == 0) 0.0 else 1.0); t += 10 } }
        assertEquals(1000, detector.signals(t).size)
    }
}
