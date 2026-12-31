package io.github.raulkivi.sosin.core

/** A position in a picture as fractions of its width and height; (0, 0) is the top left corner. */
data class PicturePoint(val x: Double, val y: Double) {
    /** Where this point ends up when the picture is turned clockwise by a multiple of 90 degrees. */
    fun rotatedClockwise(degrees: Int): PicturePoint = when (((degrees % 360) + 360) % 360) {
        90 -> PicturePoint(1 - y, x)
        180 -> PicturePoint(1 - x, 1 - y)
        270 -> PicturePoint(y, 1 - x)
        else -> this
    }

    /**
     * Where this point is seen in a view that the picture fills completely, centred, with the
     * overhanging part cut off. Aspects are width / height. The result is a fraction of the view
     * and lies outside 0..1 for points in the cut-off part.
     */
    fun inFilledView(pictureAspect: Double, viewAspect: Double): PicturePoint =
        if (pictureAspect < viewAspect) {
            PicturePoint(x, 0.5 + (y - 0.5) * viewAspect / pictureAspect)
        } else {
            PicturePoint(0.5 + (x - 0.5) * pictureAspect / viewAspect, y)
        }
}

/**
 * Divides a greyscale picture into [columns] x [rows] cells, numbered row by row from the top
 * left, and measures the brightness (0..1) of each.
 *
 * A cell's brightness is that of its brightest [patch] x [patch] pixel square, so a light much
 * smaller than a cell keeps its full brightness while single noisy pixels are averaged out.
 */
class LuminanceGrid(val columns: Int = 16, val rows: Int = 12, private val patch: Int = 4) {
    private val levels = DoubleArray(columns * rows)

    init {
        require(columns > 0 && rows > 0 && patch > 0) { "columns, rows and patch must be positive" }
    }

    /**
     * [luma] holds one unsigned byte per pixel, [rowStride] bytes apart per row and [pixelStride]
     * bytes apart within a row (the Y plane of a camera frame). The returned array is reused by
     * the next call.
     */
    fun cellLevels(luma: ByteArray, width: Int, height: Int, rowStride: Int, pixelStride: Int = 1): DoubleArray {
        levels.fill(0.0)
        val scale = 255.0 * patch * patch
        if (width < patch || height < patch) return levels
        for (cellTop in 0 until height step patch) {
            val top = minOf(cellTop, height - patch) // the last patch is moved inwards to stay inside the picture
            val rowOfCells = cellTop * rows / height * columns
            for (cellLeft in 0 until width step patch) {
                val left = minOf(cellLeft, width - patch)
                var sum = 0
                for (y in top until top + patch) {
                    var index = y * rowStride + left * pixelStride
                    repeat(patch) {
                        sum += luma[index].toInt() and 0xFF
                        index += pixelStride
                    }
                }
                val cell = rowOfCells + cellLeft * columns / width
                val level = sum / scale
                if (level > levels[cell]) levels[cell] = level
            }
        }
        return levels
    }

    /** The middle of a cell. */
    fun cellCentre(cell: Int): PicturePoint =
        PicturePoint((cell % columns + 0.5) / columns, (cell / columns + 0.5) / rows)
}
