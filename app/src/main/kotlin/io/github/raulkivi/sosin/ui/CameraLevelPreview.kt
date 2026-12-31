package io.github.raulkivi.sosin.ui

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.raulkivi.sosin.receive.ExposureLock
import io.github.raulkivi.sosin.receive.LevelSample
import io.github.raulkivi.sosin.receive.LuminanceAnalyzer
import io.github.raulkivi.sosin.receive.TrackedSpot
import java.util.concurrent.Executors

/** How long automatic exposure may adapt to the scene before it is locked and measuring starts. */
private const val EXPOSURE_SETTLE_MS = 1_000L

/**
 * Shows the back camera and, while it is on screen, reports the brightness of the flashing light
 * in every frame. A circle marks the light that is being read.
 */
@Composable
fun CameraLevelPreview(onLevel: (LevelSample) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val currentOnLevel = rememberUpdatedState(onLevel)
    var spot by remember { mutableStateOf<TrackedSpot?>(null) }

    DisposableEffect(lifecycleOwner) {
        val executor = Executors.newSingleThreadExecutor()
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var disposed = false
        var exposureLock: ExposureLock? = null
        var startMeasuring: Runnable? = null
        providerFuture.addListener({
            if (disposed) return@addListener
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            val provider = providerFuture.get()
            provider.unbindAll()
            val camera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)

            // Exposure first adapts to the scene, is then locked, and only then are frames measured.
            val lock = ExposureLock(camera).also { exposureLock = it }
            val start = Runnable {
                lock.lock(mainExecutor) {
                    if (disposed) return@lock
                    val analyzer = LuminanceAnalyzer(onSpot = { spot = it }) { sample -> currentOnLevel.value(sample) }
                    analysis.setAnalyzer(executor, analyzer)
                }
            }
            startMeasuring = start
            previewView.postDelayed(start, EXPOSURE_SETTLE_MS)
        }, mainExecutor)

        onDispose {
            disposed = true
            startMeasuring?.let(previewView::removeCallbacks)
            exposureLock?.release()
            if (providerFuture.isDone) providerFuture.get().unbindAll()
            executor.shutdown()
        }
    }

    Box(modifier) {
        AndroidView(factory = { previewView }, modifier = Modifier.matchParentSize())
        Canvas(Modifier.matchParentSize()) {
            val tracked = spot ?: return@Canvas
            val inView = tracked.position.inFilledView(tracked.pictureAspect, (size.width / size.height).toDouble())
            val centre = Offset((inView.x * size.width).toFloat(), (inView.y * size.height).toFloat())
            drawCircle(Color.Black, radius = 14.dp.toPx(), center = centre, style = Stroke(width = 4.dp.toPx()))
            drawCircle(Color.White, radius = 14.dp.toPx(), center = centre, style = Stroke(width = 2.dp.toPx()))
        }
    }
}
