package io.github.raulkivi.sosin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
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

@OptIn(ExperimentalLayoutApi::class)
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
    ActionScreen(
        modifier = modifier,
        actions = {
            state.error?.let {
                Text("Could not send: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            if (state.sending) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                PrimaryButton("Stop sending", onStop, Modifier.fillMaxWidth())
            } else {
                if (state.morse.isNotEmpty() && state.channels.isEmpty()) {
                    Text("Choose at least one way to send.", style = MaterialTheme.typography.bodySmall)
                }
                PrimaryButton("Send", onSend, Modifier.fillMaxWidth(), enabled = state.canSend)
            }
        },
    ) {
        SectionCard(title = "Message") {
            OutlinedTextField(
                value = state.text,
                onValueChange = onTextChange,
                placeholder = { Text("Type your message") },
                enabled = !state.sending,
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Message" },
                supportingText = {
                    Row {
                        Text(
                            if (state.unsupported.isEmpty()) "" else "No Morse code for: ${state.unsupported.joinToString(" ")} (skipped)",
                            modifier = Modifier.weight(1f),
                        )
                        Text("${state.text.length} / ${SendUiState.MAX_MESSAGE_LENGTH}")
                    }
                },
                isError = state.unsupported.isNotEmpty(),
            )
            MorseText(label = "Morse code", value = state.morse)
        }

        QuickMessageCard(
            messages = quickMessages,
            enabled = !state.sending,
            canAdd = QuickMessages.canAdd(quickMessages, state.text),
            onUse = onTextChange,
            onAdd = { onAddQuickMessage(state.text) },
            onRemove = onRemoveQuickMessage,
        )

        SectionCard(title = "Send with") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Channel.entries.forEach { channel ->
                    val selected = channel in state.channels
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleChannel(channel) },
                        enabled = !state.sending,
                        label = { Text(channelLabels.getValue(channel)) },
                        // A tick as well as the colour shows what is chosen.
                        leadingIcon = if (selected) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                        } else {
                            null
                        },
                    )
                }
            }
            Text(
                "${settings.wpm} words per minute · ${settings.toneHz} Hz tone. Change these in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * One-tap presets that fill the message field. Removing is a separate mode (Edit), in which a tap on
 * a message removes it, so that every touch target is a whole chip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickMessageCard(
    messages: List<String>,
    enabled: Boolean,
    canAdd: Boolean,
    onUse: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
) {
    var wantsEditing by rememberSaveable { mutableStateOf(false) }
    val editing = wantsEditing && enabled && messages.isNotEmpty()

    SectionCard(
        title = "Quick messages",
        action = {
            if (messages.isNotEmpty()) {
                TextButton(onClick = { wantsEditing = !editing }, enabled = enabled) { Text(if (editing) "Done" else "Edit") }
            }
        },
    ) {
        if (editing) {
            Text("Tap a message to remove it.", style = MaterialTheme.typography.bodySmall)
        } else if (messages.isEmpty()) {
            Text("Type a message and save it here to send it again with one tap.", style = MaterialTheme.typography.bodySmall)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            messages.forEach { message ->
                val label: @Composable () -> Unit = {
                    Text(message, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
                }
                if (editing) {
                    InputChip(
                        selected = false,
                        onClick = { onRemove(message) },
                        label = label,
                        trailingIcon = {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(InputChipDefaults.IconSize))
                        },
                        modifier = Modifier.semantics { contentDescription = "Remove quick message $message" },
                    )
                } else {
                    SuggestionChip(onClick = { onUse(message) }, enabled = enabled, label = label)
                }
            }
            if (!editing && canAdd) {
                AssistChip(
                    onClick = onAdd,
                    enabled = enabled,
                    label = { Text("Save current message") },
                    leadingIcon = {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize))
                    },
                )
            }
        }
    }
}

@Composable
fun MorseText(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value.ifEmpty { "—" },
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}
