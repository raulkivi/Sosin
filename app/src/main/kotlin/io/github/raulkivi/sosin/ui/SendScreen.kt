package io.github.raulkivi.sosin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.raulkivi.sosin.history.QuickMessages
import io.github.raulkivi.sosin.send.Channel
import io.github.raulkivi.sosin.send.SendUiState
import io.github.raulkivi.sosin.settings.MorseSettings

private val channelLabels = mapOf(
    Channel.TORCH to "Flashlight",
    Channel.SOUND to "Sound",
    Channel.VIBRATION to "Vibration",
)

@Composable
fun SendScreen(
    state: SendUiState,
    settings: MorseSettings,
    onTextChange: (String) -> Unit,
    onToggleChannel: (Channel) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    quickMessages: List<String>,
    onAddQuickMessage: (String) -> Unit,
    onRemoveQuickMessage: (String) -> Unit,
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
                } else if (state.text.length >= SendUiState.MAX_MESSAGE_LENGTH) {
                    Text("Longest message: ${SendUiState.MAX_MESSAGE_LENGTH} characters")
                }
            },
            isError = state.unsupported.isNotEmpty(),
        )

        QuickMessageRow(
            messages = quickMessages,
            enabled = !state.sending,
            canAdd = QuickMessages.canAdd(quickMessages, state.text),
            onUse = onTextChange,
            onAdd = { onAddQuickMessage(state.text) },
            onRemove = onRemoveQuickMessage,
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

        Text(
            "${settings.wpm} words per minute · ${settings.toneHz} Hz tone (change in Settings)",
            style = MaterialTheme.typography.bodySmall,
        )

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

/** One-tap presets that fill the message field; the cross on a chip removes it. */
@Composable
private fun QuickMessageRow(
    messages: List<String>,
    enabled: Boolean,
    canAdd: Boolean,
    onUse: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    Column {
        Text("Quick messages", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            messages.forEach { message ->
                InputChip(
                    selected = false,
                    onClick = { onUse(message) },
                    enabled = enabled,
                    label = {
                        Text(message, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
                    },
                    trailingIcon = {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Remove quick message $message",
                            modifier = Modifier
                                .size(InputChipDefaults.IconSize)
                                .clickable(enabled = enabled) { onRemove(message) },
                        )
                    },
                )
            }
        }
        TextButton(onClick = onAdd, enabled = enabled && canAdd) { Text("Save message as quick message") }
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
