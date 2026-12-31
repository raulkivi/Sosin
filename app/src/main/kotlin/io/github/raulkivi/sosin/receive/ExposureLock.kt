package io.github.raulkivi.sosin.receive

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import java.util.concurrent.Executor

/**
 * Freezes the camera's automatic exposure at its current value, so that a flashing light changes
 * the picture's brightness instead of being compensated away.
 */
@OptIn(ExperimentalCamera2Interop::class)
class ExposureLock(private val camera: Camera) {
    /** Locks the exposure, if the camera can, and calls [onDone] on [executor] whether or not it worked. */
    fun lock(executor: Executor, onDone: () -> Unit) {
        val supported = Camera2CameraInfo.from(camera.cameraInfo)
            .getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE) == true
        if (!supported) {
            executor.execute(onDone)
            return
        }
        val options = CaptureRequestOptions.Builder()
            .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, true)
            .build()
        Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options).addListener(onDone, executor)
    }

    /** Hands exposure back to the camera. */
    fun release() {
        Camera2CameraControl.from(camera.cameraControl).clearCaptureRequestOptions()
    }
}
