package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ToneFrequencyTrackerTest {
    private val noise = 0.001

    /** Amplitudes of five frequencies: noise everywhere, [amplitude] at [index] (if any). */
    private fun block(index: Int = -1, amplitude: Double = 0.3) =
        DoubleArray(5) { if (it == index) amplitude else noise }

    private fun tracker() = ToneFrequencyTracker(frequencyCount = 5, initialIndex = 2, switchBlocks = 4, holdBlocks = 300)

    private fun ToneFrequencyTracker.feed(blocks: Int, index: Int = -1, amplitude: Double = 0.3): List<Double?> =
        List(blocks) { accept(block(index, amplitude)) }

    @Test
    fun `starts on the configured frequency and reports levels a few blocks late`() {
        val tracker = tracker()
        assertEquals(2, tracker.lockedIndex)
        assertEquals(listOf(null, null, null, null), tracker.feed(4, index = 2))
        assertEquals(listOf(0.3, 0.3), tracker.feed(2))
        assertEquals(2, tracker.lockedIndex)
    }

    @Test
    fun `locks onto another frequency that carries a sustained tone without losing its start`() {
        val tracker = tracker()
        tracker.feed(20)
        val levels = tracker.feed(10, index = 4) + tracker.feed(4)
        assertEquals(4, tracker.lockedIndex)
        // The tone began 10 + 4 blocks ago and the output is 4 blocks late: every tone block is still reported.
        assertEquals(10, levels.count { it == 0.3 })
    }

    @Test
    fun `a burst shorter than the switch time does not move the lock`() {
        val tracker = tracker()
        tracker.feed(20)
        tracker.feed(3, index = 0)
        tracker.feed(20)
        assertEquals(2, tracker.lockedIndex)
    }

    @Test
    fun `interrupted bursts do not add up`() {
        val tracker = tracker()
        repeat(10) {
            tracker.feed(3, index = 0)
            tracker.feed(1)
        }
        assertEquals(2, tracker.lockedIndex)
    }

    @Test
    fun `a tone that is too weak or does not stand out from the other frequencies is ignored`() {
        val tracker = tracker()
        tracker.feed(50, index = 0, amplitude = 0.002) // above the noise but below the minimum amplitude
        assertEquals(2, tracker.lockedIndex)
        repeat(50) { tracker.accept(doubleArrayOf(0.30, 0.20, 0.15, 0.25, 0.20)) } // loud broadband noise
        assertEquals(2, tracker.lockedIndex)
    }

    @Test
    fun `does not hop to another frequency during the gaps of a message`() {
        val tracker = tracker()
        tracker.feed(10)
        repeat(5) {
            tracker.feed(6, index = 2) // a dot
            tracker.feed(6)
        }
        tracker.feed(30, index = 0, amplitude = 0.6) // louder interference in a word gap
        assertEquals(2, tracker.lockedIndex)
        tracker.feed(6, index = 2)
        assertEquals(2, tracker.lockedIndex)
    }

    @Test
    fun `a single dot protects the lock for longer than a word gap at that speed`() {
        val tracker = tracker()
        tracker.feed(10)
        tracker.feed(6, index = 2) // one dot of 6 blocks: the word gap is 42 blocks
        tracker.feed(10)
        tracker.feed(32, index = 0)
        assertEquals(2, tracker.lockedIndex)
    }

    @Test
    fun `moves on once the locked frequency has been silent for the hold time`() {
        val tracker = tracker()
        repeat(60) {
            tracker.feed(6, index = 2)
            tracker.feed(6)
        }
        tracker.feed(299)
        tracker.feed(10, index = 0)
        assertEquals(0, tracker.lockedIndex)
    }

    @Test
    fun `a brief false lock is given up quickly`() {
        val tracker = tracker()
        tracker.feed(5, index = 0) // 50 ms of something else, e.g. a voice
        assertEquals(0, tracker.lockedIndex)
        tracker.feed(60)
        tracker.feed(5, index = 2)
        assertEquals(2, tracker.lockedIndex)
    }

    @Test
    fun `a single frequency is always the locked one`() {
        val tracker = ToneFrequencyTracker(frequencyCount = 1, initialIndex = 0, switchBlocks = 2)
        assertNull(tracker.accept(doubleArrayOf(0.5)))
        assertNull(tracker.accept(doubleArrayOf(0.4)))
        assertEquals(0.5, tracker.accept(doubleArrayOf(0.0))!!, 0.0)
        assertEquals(0, tracker.lockedIndex)
    }
}
