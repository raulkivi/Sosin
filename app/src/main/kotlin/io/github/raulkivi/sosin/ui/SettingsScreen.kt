package io.github.raulkivi.sosin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.Alignment
import io.github.raulkivi.sosin.settings.ToneScale
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.raulkivi.sosin.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.raulkivi.sosin.settings.MorseSettings
import io.github.raulkivi.sosin.settings.TestToneUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: MorseSettings,
    onWpmChange: (Int) -> Unit,
    onToneHzChange: (Int) -> Unit,
    onReset: () -> Unit,
    testTone: TestToneUiState,
    onPlayTestTone: () -> Unit,
    onStopTestTone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The test tone must not keep sounding after the screen is left.
    val stopTestTone by rememberUpdatedState(onStopTestTone)
    DisposableEffect(Unit) { onDispose { stopTestTone() } }

    ActionScreen(modifier = modifier) {
        IntSetting(
            title = stringResource(R.string.settings_speed),
            valueText = stringResource(R.string.settings_speed_value, settings.wpm),
            description = stringResource(R.string.settings_speed_description),
            value = settings.wpm,
            range = MorseSettings.WPM_RANGE,
            step = 1,
            onChange = onWpmChange,
        )

        IntSetting(
            title = stringResource(R.string.settings_tone),
            valueText = stringResource(R.string.settings_tone_value, settings.toneHz),
            description = stringResource(R.string.settings_tone_description, HARD_TO_HEAR_HZ),
            value = settings.toneHz,
            range = MorseSettings.TONE_HZ_RANGE,
            step = MorseSettings.TONE_HZ_STEP,
            onChange = onToneHzChange,
            positionOf = ToneScale::toPosition,
            valueAt = ToneScale::toHz,
        )

        SectionCard(title = stringResource(R.string.settings_test_tone)) { TestTone(testTone, onPlayTestTone, onStopTestTone) }

        TextButton(onClick = onReset, enabled = settings != MorseSettings()) { Text(stringResource(R.string.settings_reset)) }
    }
}

@Composable
private fun TestTone(state: TestToneUiState, onPlay: () -> Unit, onStop: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (state.playing) {
            FilledTonalButton(onClick = onStop) { Text(stringResource(R.string.settings_test_stop)) }
        } else {
            FilledTonalButton(onClick = onPlay) { Text(stringResource(R.string.settings_test_play)) }
        }
        Text(
            stringResource(R.string.settings_test_description),
            style = MaterialTheme.typography.bodySmall,
        )
        state.error?.let {
            Text(stringResource(R.string.settings_test_error, it), color = MaterialTheme.colorScheme.error)
        }
    }
}

/**
 * A whole-number setting with a slider for coarse and − / + buttons for exact changes.
 * [positionOf] and [valueAt] place the values on the slider (0 to 1); by default evenly.
 */
@Composable
private fun IntSetting(
    title: String,
    valueText: String,
    description: String,
    value: Int,
    range: IntRange,
    step: Int,
    onChange: (Int) -> Unit,
    positionOf: (Int) -> Float = { (it - range.first).toFloat() / (range.last - range.first) },
    valueAt: (Float) -> Int = { range.first + (it * (range.last - range.first) / step).roundToInt() * step },
) {
    val stepCount = (range.last - range.first) / step
    val lowerLabel = stringResource(R.string.settings_lower, title.lowercase())
    val raiseLabel = stringResource(R.string.settings_raise, title.lowercase())
    SectionCard(title = title) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(valueText, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            FilledTonalIconButton(
                onClick = { onChange(value - step) },
                enabled = value > range.first,
                modifier = Modifier.semantics { contentDescription = lowerLabel },
            ) { Text("−", style = MaterialTheme.typography.titleLarge) }
            FilledTonalIconButton(
                onClick = { onChange(value + step) },
                enabled = value < range.last,
                modifier = Modifier.semantics { contentDescription = raiseLabel },
            ) { Text("+", style = MaterialTheme.typography.titleLarge) }
        }
        Slider(
            value = positionOf(value),
            onValueChange = { onChange(valueAt(it)) },
            // Marks for every step only while they can be told apart.
            steps = if (stepCount <= MAX_SLIDER_MARKS) stepCount - 1 else 0,
            // A screen reader says what is being set and to what, not just a percentage.
            modifier = Modifier.semantics {
                contentDescription = title
                stateDescription = valueText
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${range.first}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${range.last}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private const val MAX_SLIDER_MARKS = 20
private const val HARD_TO_HEAR_HZ = 15_000
