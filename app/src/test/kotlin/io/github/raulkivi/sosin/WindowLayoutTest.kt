package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.ui.WindowLayout
import org.junit.Assert.assertEquals
import org.junit.Test

class WindowLayoutTest {
    @Test
    fun `an upright phone has the tabs at the bottom and one pane`() {
        assertEquals(WindowLayout(sideNavigation = false, twoPanes = false), WindowLayout.of(widthDp = 360, heightDp = 780))
    }

    @Test
    fun `a phone on its side moves the tabs to the side, to leave the height to the content`() {
        assertEquals(WindowLayout(sideNavigation = true, twoPanes = false), WindowLayout.of(widthDp = 780, heightDp = 360))
    }

    @Test
    fun `an unfolded phone or a tablet shows two panes with the tabs at the bottom`() {
        assertEquals(WindowLayout(sideNavigation = false, twoPanes = true), WindowLayout.of(widthDp = 900, heightDp = 800))
    }

    @Test
    fun `a wide and low window gets both`() {
        assertEquals(WindowLayout(sideNavigation = true, twoPanes = true), WindowLayout.of(widthDp = 1000, heightDp = 400))
    }

    @Test
    fun `the limits themselves count as large enough`() {
        assertEquals(WindowLayout(sideNavigation = false, twoPanes = true), WindowLayout.of(widthDp = 840, heightDp = 480))
        assertEquals(WindowLayout(sideNavigation = true, twoPanes = false), WindowLayout.of(widthDp = 839, heightDp = 479))
    }

    @Test
    fun `a small split-screen window that is taller than wide keeps the tabs at the bottom`() {
        assertEquals(WindowLayout(sideNavigation = false, twoPanes = false), WindowLayout.of(widthDp = 360, heightDp = 400))
    }
}
