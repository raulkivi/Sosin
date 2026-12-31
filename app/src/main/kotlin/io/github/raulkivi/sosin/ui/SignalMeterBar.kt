package io.github.raulkivi.sosin.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.raulkivi.sosin.receive.SignalMeter

/**
 * A bar for the current signal level with a line at the on/off threshold.
 * [meter] is read while drawing only, so a new value redraws the bar without recomposing anything.
 */
@Composable
fun SignalMeterBar(meter: () -> SignalMeter, modifier: Modifier = Modifier) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val aboveColor = MaterialTheme.colorScheme.primary
    val belowColor = MaterialTheme.colorScheme.outline
    val markerColor = MaterialTheme.colorScheme.onSurface

    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(BAR_HEIGHT + MARKER_OVERHANG * 2)
                .clearAndSetSemantics { contentDescription = "Signal level meter" },
        ) {
            val current = meter()
            val overhang = MARKER_OVERHANG.toPx()
            val barHeight = size.height - 2 * overhang
            val corner = CornerRadius(barHeight / 2)
            drawRoundRect(trackColor, Offset(0f, overhang), Size(size.width, barHeight), corner)
            val level = current.level.coerceIn(0f, 1f)
            if (level > 0f) {
                drawRoundRect(
                    color = if (current.level > current.threshold) aboveColor else belowColor,
                    topLeft = Offset(0f, overhang),
                    size = Size(size.width * level, barHeight),
                    cornerRadius = corner,
                )
            }
            val markerX = size.width * current.threshold.coerceIn(0f, 1f)
            drawLine(markerColor, Offset(markerX, 0f), Offset(markerX, size.height), strokeWidth = MARKER_WIDTH.toPx())
        }
        Text(
            "Bar: signal level. Line: the level that counts as a signal. " +
                "The bar should jump past the line on every dot and dash and fall well below it in between.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private val BAR_HEIGHT = 12.dp
private val MARKER_OVERHANG = 4.dp
private val MARKER_WIDTH = 2.dp
