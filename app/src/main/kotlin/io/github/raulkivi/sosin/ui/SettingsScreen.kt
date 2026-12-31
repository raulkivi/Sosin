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
import androidx.compose.runtime.Composable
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
            title = "Speed",
            valueText = "${settings.wpm} words per minute",
            description = "How fast messages are sent. The receiver detects the sender's speed by itself.",
            value = settings.wpm,
            range = MorseSettings.WPM_RANGE,
            step = 1,
            onChange = onWpmChange,
        )

        IntSetting(
            title = "Tone frequency",
            valueText = "${settings.toneHz} Hz",
            description = "Pitch of the beeps that are sent. A receiving phone finds the tone by itself " +
                "(${MorseSettings.TONE_HZ_RANGE.first}–${MorseSettings.TONE_HZ_RANGE.last} Hz) and starts listening at its own setting.",
            value = settings.toneHz,
            range = MorseSettings.TONE_HZ_RANGE,
            step = MorseSettings.TONE_HZ_STEP,
            onChange = onToneHzChange,
        )

        SectionCard(title = "Test tone") { TestTone(testTone, onPlayTestTone, onStopTestTone) }

        TextButton(onClick = onReset, enabled = settings != MorseSettings()) { Text("Reset to defaults") }
    }
}

@Composable
private fun TestTone(state: TestToneUiState, onPlay: () -> Unit, onStop: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (state.playing) {
            FilledTonalButton(onClick = onStop) { Text("Stop test tone") }
        } else {
            FilledTonalButton(onClick = onPlay) { Text("Play test tone") }
        }
        Text(
            "Plays the letter V (· · · –) at the speed and frequency above, so you can check volume and pitch.",
            style = MaterialTheme.typography.bodySmall,
        )
        state.error?.let {
            Text("The test tone could not be played: $it", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun IntSetting(
    title: String,
    valueText: String,
    description: String,
    value: Int,
    range: IntRange,
    step: Int,
    onChange: (Int) -> Unit,
) {
    SectionCard(title = title) {
        Text(valueText, style = MaterialTheme.typography.titleLarge)
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first) / step - 1,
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
