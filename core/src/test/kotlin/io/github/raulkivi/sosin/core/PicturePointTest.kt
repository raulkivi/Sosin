package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Test

class PicturePointTest {
    private fun assertPoint(expected: PicturePoint, actual: PicturePoint) {
        assertEquals(expected.x, actual.x, 1e-9)
        assertEquals(expected.y, actual.y, 1e-9)
    }

    @Test
    fun `no rotation leaves the point where it is`() {
        assertPoint(PicturePoint(0.2, 0.3), PicturePoint(0.2, 0.3).rotatedClockwise(0))
    }

    @Test
    fun `quarter turn clockwise moves the top left to the top right`() {
        assertPoint(PicturePoint(1.0, 0.0), PicturePoint(0.0, 0.0).rotatedClockwise(90))
        assertPoint(PicturePoint(0.7, 0.2), PicturePoint(0.2, 0.3).rotatedClockwise(90))
    }

    @Test
    fun `half turn mirrors both axes`() {
        assertPoint(PicturePoint(0.8, 0.7), PicturePoint(0.2, 0.3).rotatedClockwise(180))
    }

    @Test
    fun `three quarter turn moves the top left to the bottom left`() {
        assertPoint(PicturePoint(0.0, 1.0), PicturePoint(0.0, 0.0).rotatedClockwise(270))
        assertPoint(PicturePoint(0.3, 0.8), PicturePoint(0.2, 0.3).rotatedClockwise(270))
    }

    @Test
    fun `four quarter turns return to the start`() {
        var p = PicturePoint(0.2, 0.3)
        repeat(4) { p = p.rotatedClockwise(90) }
        assertPoint(PicturePoint(0.2, 0.3), p)
    }

    @Test
    fun `same shape picture and view map one to one`() {
        assertPoint(PicturePoint(0.25, 0.75), PicturePoint(0.25, 0.75).inFilledView(pictureAspect = 4.0 / 3, viewAspect = 4.0 / 3))
    }

    @Test
    fun `a tall picture filling a wide view is cropped at top and bottom`() {
        // Picture 3:4 (portrait) in a 4:3 view: width fits, the picture is 16/9 times as high as the view.
        val picture = 3.0 / 4
        val view = 4.0 / 3
        assertPoint(PicturePoint(0.5, 0.5), PicturePoint(0.5, 0.5).inFilledView(picture, view))
        assertPoint(PicturePoint(0.1, 0.5 + 0.1 * 16 / 9), PicturePoint(0.1, 0.6).inFilledView(picture, view))
        // The top edge of the picture lies above the view.
        assertEquals(0.5 - 0.5 * 16 / 9, PicturePoint(0.5, 0.0).inFilledView(picture, view).y, 1e-9)
    }

    @Test
    fun `a wide picture filling a tall view is cropped at the sides`() {
        val mapped = PicturePoint(0.6, 0.2).inFilledView(pictureAspect = 2.0, viewAspect = 1.0)
        assertPoint(PicturePoint(0.5 + 0.1 * 2, 0.2), mapped)
    }
}
