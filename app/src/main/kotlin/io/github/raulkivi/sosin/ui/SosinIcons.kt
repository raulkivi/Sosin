package io.github.raulkivi.sosin.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** The app's own line icons, drawn on a 24 x 24 grid with a 2 wide rounded stroke. */
object SosinIcons {
    /** Sending: a flash of light. */
    val Flash by lazy { icon("Flash", "M13,2L4,14h7l-1,8l9,-12h-7z") }

    /** Receiving: waves arriving at a point. */
    val Waves by lazy {
        icon(
            "Waves",
            circle(12f, 12f, 2f),
            "M7.8,16.2a6,6 0 0 1 0,-8.4",
            "M16.2,7.8a6,6 0 0 1 0,8.4",
            "M5,19a10,10 0 0 1 0,-14",
            "M19,5a10,10 0 0 1 0,14",
        )
    }

    /** History: a clock. */
    val Clock by lazy { icon("Clock", circle(12f, 12f, 9f), "M12,7v5l3,2") }

    /** Settings: sliders. */
    val Sliders by lazy {
        icon(
            "Sliders",
            "M4,6h9.8", "M18.2,6H20", circle(16f, 6f, 2.2f),
            "M4,12h3.8", "M12.2,12H20", circle(10f, 12f, 2.2f),
            "M4,18h10.8", "M19.2,18H20", circle(17f, 18f, 2.2f),
        )
    }

    val Sound by lazy { icon("Sound", "M11,5L6,9H3v6h3l5,4z", "M15.5,8.5a5,5 0 0 1 0,7", "M18.5,5.5a9,9 0 0 1 0,13") }

    val Vibration by lazy {
        icon("Vibration", "M10,4h4a2,2 0 0 1 2,2v12a2,2 0 0 1 -2,2h-4a2,2 0 0 1 -2,-2V6a2,2 0 0 1 2,-2z", "M4,9v6", "M20,9v6")
    }

    val Microphone by lazy {
        icon("Microphone", "M12,3a3,3 0 0 0 -3,3v6a3,3 0 0 0 6,0V6a3,3 0 0 0 -3,-3z", "M5,11a7,7 0 0 0 14,0", "M12,18v3")
    }

    val Camera by lazy { icon("Camera", "M4,8h3l2,-3h6l2,3h3v11H4z", circle(12f, 13f, 3.5f)) }

    val Stop by lazy { icon("Stop", "M8,6h8a2,2 0 0 1 2,2v8a2,2 0 0 1 -2,2H8a2,2 0 0 1 -2,-2V8a2,2 0 0 1 2,-2z") }

    val Arrow by lazy { icon("Arrow", "M5,12h14", "M13,6l6,6l-6,6") }

    val Check by lazy { icon("Check", "M5,12l5,5l9,-10") }

    private fun circle(cx: Float, cy: Float, r: Float) = "M${cx - r},${cy}a$r,$r 0 1,0 ${2 * r},0a$r,$r 0 1,0 ${-2 * r},0"

    private fun icon(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach {
                addPath(
                    pathData = PathParser().parsePathString(it).toNodes(),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
