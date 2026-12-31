package io.github.raulkivi.sosin.receive

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

/** Reports the average brightness (0..1) of the centre of each camera frame. */
class LuminanceAnalyzer(private val onLevel: (LevelSample) -> Unit) : ImageAnalysis.Analyzer {
    override fun analyze(image: ImageProxy) {
        image.use {
            val plane = it.planes[0] // Y (luminance) plane of YUV_420_888
            val buffer = plane.buffer
            var sum = 0L
            var count = 0
            for (y in it.height / 4 until it.height * 3 / 4 step STEP) {
                for (x in it.width / 4 until it.width * 3 / 4 step STEP) {
                    sum += buffer.get(y * plane.rowStride + x * plane.pixelStride).toInt() and 0xFF
                    count++
                }
            }
            if (count > 0) onLevel(LevelSample(SystemClock.elapsedRealtime(), sum / (count * 255.0)))
        }
    }

    private companion object {
        const val STEP = 8
    }
}
