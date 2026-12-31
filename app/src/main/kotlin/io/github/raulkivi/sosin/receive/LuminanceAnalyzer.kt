package io.github.raulkivi.sosin.receive

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import io.github.raulkivi.sosin.core.BrightSpotTracker
import io.github.raulkivi.sosin.core.LuminanceGrid
import io.github.raulkivi.sosin.core.PicturePoint

/** Where the tracked light is in the upright camera picture, whose shape is [pictureAspect] (width / height). */
data class TrackedSpot(val position: PicturePoint, val pictureAspect: Double)

/**
 * Reports the brightness (0..1) of the flashing light found in the camera frames, and where it is.
 * The measuring is done by [grid] and [tracker]; this class only hands them the frame.
 */
class LuminanceAnalyzer(
    private val grid: LuminanceGrid = LuminanceGrid(),
    private val tracker: BrightSpotTracker = BrightSpotTracker(),
    private val onSpot: (TrackedSpot?) -> Unit = {},
    private val onLevel: (LevelSample) -> Unit,
) : ImageAnalysis.Analyzer {
    private var luma = ByteArray(0)
    private var spot: TrackedSpot? = null

    override fun analyze(image: ImageProxy) {
        image.use {
            val plane = it.planes[0] // Y (luminance) plane of YUV_420_888
            val buffer = plane.buffer
            buffer.rewind()
            if (luma.size != buffer.remaining()) luma = ByteArray(buffer.remaining())
            buffer.get(luma)

            val cells = grid.cellLevels(luma, it.width, it.height, plane.rowStride, plane.pixelStride)
            tracker.accept(SystemClock.elapsedRealtime(), cells)
                .forEach { reading -> onLevel(LevelSample(reading.timestampMs, reading.level)) }

            val rotation = it.imageInfo.rotationDegrees
            val sideways = rotation % 180 != 0
            val found = tracker.spotCell?.let { cell ->
                TrackedSpot(
                    position = grid.cellCentre(cell).rotatedClockwise(rotation),
                    pictureAspect = if (sideways) it.height.toDouble() / it.width else it.width.toDouble() / it.height,
                )
            }
            if (found != spot) {
                spot = found
                onSpot(found)
            }
        }
    }
}
