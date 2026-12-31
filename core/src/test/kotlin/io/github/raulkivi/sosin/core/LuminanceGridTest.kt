package io.github.raulkivi.sosin.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LuminanceGridTest {
    private fun image(width: Int, height: Int, rowStride: Int = width, pixelStride: Int = 1, value: (x: Int, y: Int) -> Int): ByteArray {
        val bytes = ByteArray(rowStride * height) { 0x55 } // padding has a value that must never be read
        for (y in 0 until height) for (x in 0 until width) bytes[y * rowStride + x * pixelStride] = value(x, y).toByte()
        return bytes
    }

    @Test
    fun `uniform image gives the same level in every cell`() {
        val grid = LuminanceGrid(columns = 4, rows = 3)
        val cells = grid.cellLevels(image(64, 48) { _, _ -> 51 }, 64, 48, 64)
        assertEquals(12, cells.size)
        assertTrue(cells.all { kotlin.math.abs(it - 0.2) < 1e-9 })
    }

    @Test
    fun `bytes are read as unsigned and white is 1`() {
        val grid = LuminanceGrid(columns = 2, rows = 2)
        val cells = grid.cellLevels(image(16, 16) { _, _ -> 255 }, 16, 16, 16)
        assertArrayEquals(doubleArrayOf(1.0, 1.0, 1.0, 1.0), cells, 1e-9)
    }

    @Test
    fun `cells are numbered row by row from the top left`() {
        val grid = LuminanceGrid(columns = 4, rows = 3)
        // 64x48 image, cells of 16x16 pixels; light up the cell in column 2, row 1.
        val cells = grid.cellLevels(image(64, 48) { x, y -> if (x in 32 until 48 && y in 16 until 32) 200 else 10 }, 64, 48, 64)
        val brightest = cells.indices.maxByOrNull { cells[it] }
        assertEquals(1 * 4 + 2, brightest)
        assertEquals(200 / 255.0, cells[6], 1e-9)
        assertEquals(10 / 255.0, cells[0], 1e-9)
    }

    @Test
    fun `a small light keeps its full brightness instead of being averaged away`() {
        val grid = LuminanceGrid(columns = 4, rows = 3, patch = 4)
        // One 4x4 pixel light in a 16x16 pixel cell: its average would be only 1/16 of the difference.
        val cells = grid.cellLevels(image(64, 48) { x, y -> if (x in 4 until 8 && y in 8 until 12) 250 else 20 }, 64, 48, 64)
        assertEquals(250 / 255.0, cells[0], 1e-9)
        assertEquals(20 / 255.0, cells[1], 1e-9)
    }

    @Test
    fun `a single hot pixel is diluted by its patch`() {
        val grid = LuminanceGrid(columns = 1, rows = 1, patch = 4)
        val cells = grid.cellLevels(image(16, 16) { x, y -> if (x == 5 && y == 5) 255 else 0 }, 16, 16, 16)
        assertEquals(1.0 / 16, cells[0], 1e-9)
    }

    @Test
    fun `honours row and pixel stride`() {
        val grid = LuminanceGrid(columns = 2, rows = 1)
        val bytes = image(16, 8, rowStride = 40, pixelStride = 2) { x, _ -> if (x < 8) 30 else 120 }
        val cells = grid.cellLevels(bytes, 16, 8, rowStride = 40, pixelStride = 2)
        assertArrayEquals(doubleArrayOf(30 / 255.0, 120 / 255.0), cells, 1e-9)
    }

    @Test
    fun `tolerates a last row without padding and sizes that are no multiple of the patch`() {
        val grid = LuminanceGrid(columns = 2, rows = 2)
        val width = 18
        val height = 10
        val rowStride = 24
        val full = image(width, height, rowStride) { _, _ -> 100 }
        val truncated = full.copyOf(rowStride * (height - 1) + width) // as camera buffers often are
        val cells = grid.cellLevels(truncated, width, height, rowStride)
        assertTrue(cells.all { kotlin.math.abs(it - 100 / 255.0) < 1e-9 })
    }

    @Test
    fun `reuses the same result array`() {
        val grid = LuminanceGrid(columns = 2, rows = 2)
        val first = grid.cellLevels(image(16, 16) { _, _ -> 255 }, 16, 16, 16)
        val second = grid.cellLevels(image(16, 16) { _, _ -> 0 }, 16, 16, 16)
        assertSame(first, second)
        assertArrayEquals(doubleArrayOf(0.0, 0.0, 0.0, 0.0), second, 1e-9)
    }

    @Test
    fun `cell centre is given as a fraction of the picture`() {
        val grid = LuminanceGrid(columns = 4, rows = 2)
        assertEquals(PicturePoint(0.125, 0.25), grid.cellCentre(0))
        assertEquals(PicturePoint(0.875, 0.75), grid.cellCentre(7))
    }
}
