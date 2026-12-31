package io.github.raulkivi.sosin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text("Morse signal", style = MaterialTheme.typography.titleMedium)

        IntSetting(
            title = "Speed: ${settings.wpm} words per minute",
            description = "How fast messages are sent. The receiver detects the sender's speed by itself.",
            value = settings.wpm,
            range = MorseSettings.WPM_RANGE,
            step = 1,
            onChange = onWpmChange,
        )

        IntSetting(
            title = "Tone frequency: ${settings.toneHz} Hz",
            description = "Pitch of the beeps that are sent. A receiving phone finds the tone by itself " +
                "(${MorseSettings.TONE_HZ_RANGE.first}–${MorseSettings.TONE_HZ_RANGE.last} Hz) and starts listening at its own setting.",
            value = settings.toneHz,
            range = MorseSettings.TONE_HZ_RANGE,
            step = MorseSettings.TONE_HZ_STEP,
            onChange = onToneHzChange,
        )

        TestTone(testTone, onPlayTestTone, onStopTestTone)

        OutlinedButton(onClick = onReset, enabled = settings != MorseSettings()) { Text("Reset to defaults") }
    }
}

@Composable
private fun TestTone(state: TestToneUiState, onPlay: () -> Unit, onStop: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (state.playing) {
            OutlinedButton(onClick = onStop) { Text("Stop test tone") }
        } else {
            Button(onClick = onPlay) { Text("Play test tone") }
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
    description: String,
    value: Int,
    range: IntRange,
    step: Int,
    onChange: (Int) -> Unit,
) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first) / step - 1,
        )
        Text(description, style = MaterialTheme.typography.bodySmall)
    }
}
