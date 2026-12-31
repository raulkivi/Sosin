package io.github.raulkivi.sosin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.raulkivi.sosin.send.Channel
import io.github.raulkivi.sosin.send.SendUiState

private val channelLabels = mapOf(
    Channel.TORCH to "Flashlight",
    Channel.SOUND to "Sound",
    Channel.VIBRATION to "Vibration",
)

@Composable
fun SendScreen(
    state: SendUiState,
    onTextChange: (String) -> Unit,
    onToggleChannel: (Channel) -> Unit,
    onWpmChange: (Int) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = state.text,
            onValueChange = onTextChange,
            label = { Text("Message") },
            enabled = !state.sending,
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
            supportingText = {
                if (state.unsupported.isNotEmpty()) {
                    Text("No Morse code for: ${state.unsupported.joinToString(" ")} (skipped)")
                }
            },
            isError = state.unsupported.isNotEmpty(),
        )

        MorseText(label = "Morse", value = state.morse)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Channel.entries.forEach { channel ->
                FilterChip(
                    selected = channel in state.channels,
                    onClick = { onToggleChannel(channel) },
                    enabled = !state.sending,
                    label = { Text(channelLabels.getValue(channel)) },
                )
            }
        }

        Column {
            Text("Speed: ${state.wpm} words per minute", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = state.wpm.toFloat(),
                onValueChange = { onWpmChange(it.toInt()) },
                valueRange = SendUiState.WPM_RANGE.first.toFloat()..SendUiState.WPM_RANGE.last.toFloat(),
                steps = SendUiState.WPM_RANGE.last - SendUiState.WPM_RANGE.first - 1,
                enabled = !state.sending,
            )
        }

        if (state.sending) {
            OutlinedButton(onClick = onStop, modifier = Modifier.fillMaxWidth()) { Text("Stop") }
        } else {
            Button(onClick = onSend, enabled = state.canSend, modifier = Modifier.fillMaxWidth()) { Text("Send") }
        }

        state.error?.let {
            Text("Could not send: $it", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun MorseText(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(
            value.ifEmpty { "—" },
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}
