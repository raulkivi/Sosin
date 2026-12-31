package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.receive.LevelHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelHistoryTest {
    @Test
    fun `a new history is empty`() {
        assertTrue(LevelHistory(capacity = 3).bars().isEmpty())
    }

    @Test
    fun `levels come back oldest first with whether they counted as a signal`() {
        val history = LevelHistory(capacity = 3)
        history.add(level = 0.2f, threshold = 0.5f)
        history.add(level = 0.9f, threshold = 0.5f)
        assertEquals(listOf(LevelHistory.Bar(0.2f, false), LevelHistory.Bar(0.9f, true)), history.bars())
    }

    @Test
    fun `only the most recent levels are kept`() {
        val history = LevelHistory(capacity = 3)
        listOf(0.1f, 0.2f, 0.3f, 0.4f, 0.5f).forEach { history.add(it, threshold = 1f) }
        assertEquals(listOf(0.3f, 0.4f, 0.5f), history.bars().map { it.level })
    }

    @Test
    fun `levels outside the scale are brought into it`() {
        val history = LevelHistory(capacity = 2)
        history.add(level = 1.7f, threshold = 0.5f)
        history.add(level = -0.3f, threshold = 0.5f)
        assertEquals(listOf(1f, 0f), history.bars().map { it.level })
    }

    @Test
    fun `clearing forgets everything`() {
        val history = LevelHistory(capacity = 2)
        history.add(0.5f, 0.1f)
        history.clear()
        assertTrue(history.bars().isEmpty())
    }
}
