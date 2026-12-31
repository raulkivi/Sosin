package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrightSpotTrackerTest {
    private val cellCount = 12
    private val frameMs = 33L
    private var t = 0L

    private fun frame(background: Double = 0.2, vararg bright: Pair<Int, Double>): DoubleArray =
        DoubleArray(cellCount) { background }.also { cells -> bright.forEach { (cell, level) -> cells[cell] = level } }

    private fun BrightSpotTracker.feed(cells: DoubleArray, frames: Int = 1): List<LevelReading> {
        val readings = mutableListOf<LevelReading>()
        repeat(frames) {
            readings += accept(t, cells)
            t += frameMs
        }
        return readings
    }

    @Test
    fun `reports nothing while no cell is flashing`() {
        val tracker = BrightSpotTracker()
        val readings = tracker.feed(frame(0.2, 3 to 0.9), frames = 60) // a steady lamp is not a signal
        assertTrue(readings.isEmpty())
        assertNull(tracker.spotCell)
    }

    @Test
    fun `ignores variation below the minimum`() {
        val tracker = BrightSpotTracker(minVariation = 0.1)
        tracker.feed(frame(0.2), frames = 10)
        assertTrue(tracker.feed(frame(0.2, 5 to 0.27), frames = 10).isEmpty())
    }

    @Test
    fun `locks onto the flashing cell wherever it is and reports its level`() {
        val tracker = BrightSpotTracker()
        tracker.feed(frame(0.2, 3 to 0.9), frames = 10) // steady lamp in cell 3, signal light off
        val on = tracker.feed(frame(0.2, 3 to 0.9, 11 to 0.6)) // small light in the corner turns on
        assertEquals(11, tracker.spotCell)
        assertEquals(0.6, on.last().level, 1e-9)
        val off = tracker.feed(frame(0.2, 3 to 0.9))
        assertEquals(listOf(0.2), off.map { it.level })
        assertEquals(11, tracker.spotCell)
    }

    @Test
    fun `replays the recent history of the spot when it is first found`() {
        val tracker = BrightSpotTracker(windowMs = 1000)
        tracker.feed(frame(0.2, 3 to 0.9), frames = 10)
        val firstOnMs = t
        val readings = tracker.feed(frame(0.2, 3 to 0.9, 7 to 0.8))
        // The ten dark frames of cell 7 come first, with their own timestamps, then the bright one.
        assertEquals(11, readings.size)
        assertEquals((0..10).map { it * frameMs }, readings.map { it.timestampMs })
        assertTrue(readings.dropLast(1).all { it.level == 0.2 })
        assertEquals(LevelReading(firstOnMs, 0.8), readings.last())
        // From then on there is exactly one reading per frame.
        assertEquals(1, tracker.feed(frame(0.2, 3 to 0.9)).size)
    }

    @Test
    fun `replay only reaches back as far as the window`() {
        val tracker = BrightSpotTracker(windowMs = 330)
        tracker.feed(frame(0.2), frames = 100)
        val readings = tracker.feed(frame(0.2, 7 to 0.8))
        assertEquals(11, readings.size) // 330 ms of history at 33 ms per frame, plus the current frame
    }

    @Test
    fun `keeps reading the same spot after the flashing stops`() {
        val tracker = BrightSpotTracker(windowMs = 1000)
        tracker.feed(frame(0.2, 3 to 0.9), frames = 10)
        tracker.feed(frame(0.2, 3 to 0.9, 7 to 0.8), frames = 5)
        val quiet = tracker.feed(frame(0.2, 3 to 0.9), frames = 100) // long silence, well past the window
        assertEquals(100, quiet.size)
        assertTrue(quiet.all { it.level == 0.2 }) // never jumps to the lamp
        assertEquals(7, tracker.spotCell)
    }

    @Test
    fun `follows a light that spans or drifts between cells`() {
        val tracker = BrightSpotTracker(windowMs = 1000)
        tracker.feed(frame(0.2), frames = 10)
        tracker.feed(frame(0.2, 5 to 0.9), frames = 5)
        tracker.feed(frame(0.2), frames = 5)
        // The hand moved: the light now shows up in the neighbouring cell.
        val moved = tracker.feed(frame(0.2, 6 to 0.9), frames = 5)
        assertTrue(moved.all { it.level == 0.9 })
        val off = tracker.feed(frame(0.2), frames = 5)
        assertTrue(off.all { it.level == 0.2 })
        // Once the old cell's flashes have left the window only the new cell is tracked.
        tracker.feed(frame(0.2, 6 to 0.9), frames = 40)
        assertEquals(6, tracker.spotCell)
    }

    @Test
    fun `prefers the strongly flashing cell over a faintly flickering one`() {
        val tracker = BrightSpotTracker()
        tracker.feed(frame(0.2, 2 to 0.5), frames = 5)
        // Cell 2 flickers a little (0.5 -> 0.65) and is bright; cell 9 flashes strongly.
        val readings = tracker.feed(frame(0.2, 2 to 0.65, 9 to 0.9), frames = 3)
        assertEquals(9, tracker.spotCell)
        assertEquals(0.9, readings.last().level, 1e-9)
        assertEquals(0.2, tracker.feed(frame(0.2, 2 to 0.65)).single().level, 1e-9)
    }

    @Test
    fun `reset forgets the spot`() {
        val tracker = BrightSpotTracker()
        tracker.feed(frame(0.2), frames = 5)
        tracker.feed(frame(0.2, 4 to 0.9), frames = 5)
        tracker.reset()
        assertNull(tracker.spotCell)
        assertTrue(tracker.feed(frame(0.2, 4 to 0.9), frames = 5).isEmpty())
    }

    @Test
    fun `a change of grid size starts over`() {
        val tracker = BrightSpotTracker()
        tracker.feed(frame(0.2), frames = 5)
        tracker.feed(frame(0.2, 4 to 0.9), frames = 2)
        assertTrue(tracker.accept(t, DoubleArray(6) { 0.3 }).isEmpty())
        assertNull(tracker.spotCell)
    }

    @Test
    fun `does not keep a reference to the caller's array`() {
        val tracker = BrightSpotTracker()
        val cells = frame(0.2)
        repeat(5) { tracker.accept(t, cells); t += frameMs }
        cells[4] = 0.9 // the analyzer reuses one array for every frame
        val readings = tracker.accept(t, cells)
        assertEquals(6, readings.size)
        assertEquals(0.2, readings.first().level, 1e-9)
        assertEquals(0.9, readings.last().level, 1e-9)
    }

    @Test
    fun `a small off-centre light among a bright steady scene decodes end to end`() {
        val codec = MorseCodec(Alphabets.internationalWithEstonian)
        val tracker = BrightSpotTracker()
        val receiver = MorseReceiver(codec, EdgeDetector(minContrastRatio = 1.2, minAbsoluteRange = 0.08))
        val signals = listOf(Signal(false, 1500)) +
            SignalScheduler(MorseTiming.fromWpm(10)).schedule(codec.encode("SOS TERE")) + Signal(false, 2000)
        // A window (cells 0..2) is far brighter than the light ever gets; the light is in the corner.
        // Averaged over the whole picture the light would change the level by about 2 %.
        signals.forEach { signal ->
            val end = t + signal.durationMs
            while (t < end) {
                val cells = frame(0.15, 0 to 0.95, 1 to 0.95, 2 to 0.9, 11 to if (signal.on) 0.45 else 0.15)
                tracker.accept(t, cells).forEach { receiver.accept(it.timestampMs, it.level) }
                t += frameMs
            }
        }
        assertEquals("SOS TERE", receiver.snapshot(t).text)
        assertEquals(11, tracker.spotCell)
    }
}
