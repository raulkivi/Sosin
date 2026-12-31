package io.github.raulkivi.sosin.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.raulkivi.sosin.R
import io.github.raulkivi.sosin.receive.LevelHistory
import io.github.raulkivi.sosin.receive.SignalMeter
import kotlinx.coroutines.delay

/**
 * The signal level of the last couple of seconds as a row of bars, newest on the right, with a dashed line at
 * the on/off threshold. Bars above the line are lit. [meter] is read on a timer and while drawing only, so new
 * values redraw the bars without recomposing anything else.
 *
 * It redraws for as long as it is shown; a screen test that shows it must not wait for the screen to settle.
 */
@Composable
fun SignalMeterBar(meter: () -> SignalMeter, modifier: Modifier = Modifier) {
    val signalColor = MaterialTheme.colorScheme.primary
    val quietColor = MaterialTheme.colorScheme.outline
    val lineColor = MaterialTheme.colorScheme.onSurface
    val description = stringResource(R.string.meter_description)
    val history = remember { LevelHistory(BAR_COUNT) }
    var drawn by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            val current = meter()
            history.add(current.level, current.threshold)
            drawn++
            delay(SAMPLE_MS)
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.fillMaxWidth().height(BARS_HEIGHT).clearAndSetSemantics { contentDescription = description }) {
            drawn // redraw on every new sample
            val gap = BAR_GAP.toPx()
            val barWidth = (size.width - gap * (BAR_COUNT - 1)) / BAR_COUNT
            val bars = history.bars()
            val first = BAR_COUNT - bars.size
            bars.forEachIndexed { index, bar ->
                val height = maxOf(barWidth, size.height * bar.level)
                drawRoundRect(
                    color = if (bar.signal) signalColor else quietColor,
                    topLeft = Offset((first + index) * (barWidth + gap), size.height - height),
                    size = Size(barWidth, height),
                    cornerRadius = CornerRadius(barWidth / 2),
                )
            }
            val lineY = size.height * (1f - meter().threshold.coerceIn(0f, 1f))
            drawLine(
                color = lineColor,
                start = Offset(0f, lineY),
                end = Offset(size.width, lineY),
                strokeWidth = LINE_WIDTH.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
            )
        }
        Text(stringResource(R.string.meter_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private const val BAR_COUNT = 32
private const val SAMPLE_MS = 60L
private val BARS_HEIGHT = 64.dp
private val BAR_GAP = 4.dp
private val LINE_WIDTH = 1.dp
