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
import io.github.raulkivi.sosin.send.LocationProblem
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.material.icons.filled.LocationOn
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.pm.PackageManager
import android.Manifest
import androidx.compose.ui.res.stringResource
import io.github.raulkivi.sosin.R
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

private val LOCATION_PERMISSIONS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

private val channelLabels = mapOf(
    Channel.TORCH to R.string.channel_torch,
    Channel.SOUND to R.string.channel_sound,
    Channel.VIBRATION to R.string.channel_vibration,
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
    onAddLocation: () -> Unit,
    quickMessages: List<String>,
    onAddQuickMessage: (String) -> Unit,
    onRemoveQuickMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val messageLabel = stringResource(R.string.send_message_title)
    val context = LocalContext.current
    var locationDenied by remember { mutableStateOf(false) }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        // An approximate position is enough to be useful, so either permission will do.
        locationDenied = granted.values.none { it }
        if (!locationDenied) onAddLocation()
    }

    fun addLocation() {
        if (LOCATION_PERMISSIONS.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) {
            locationDenied = false
            onAddLocation()
        } else {
            locationPermission.launch(LOCATION_PERMISSIONS)
        }
    }

    ActionScreen(
        modifier = modifier,
        actions = {
            state.error?.let {
                Text(stringResource(R.string.send_error, it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            if (state.sending) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                PrimaryButton(stringResource(R.string.send_stop), onStop, Modifier.fillMaxWidth())
            } else {
                if (state.morse.isNotEmpty() && state.channels.isEmpty()) {
                    Text(stringResource(R.string.send_choose_channel), style = MaterialTheme.typography.bodySmall)
                }
                PrimaryButton(stringResource(R.string.send_action), onSend, Modifier.fillMaxWidth(), enabled = state.canSend)
            }
        },
    ) {
        SectionCard(title = messageLabel) {
            OutlinedTextField(
                value = state.text,
                onValueChange = onTextChange,
                placeholder = { Text(stringResource(R.string.send_message_placeholder)) },
                enabled = !state.sending,
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = messageLabel },
                supportingText = {
                    Row {
                        Text(
                            if (state.unsupported.isEmpty()) "" else stringResource(R.string.send_unsupported, state.unsupported.joinToString(" ")),
                            modifier = Modifier.weight(1f),
                        )
                        Text(stringResource(R.string.send_length, state.text.length, SendUiState.MAX_MESSAGE_LENGTH))
                    }
                },
                isError = state.unsupported.isNotEmpty(),
            )
            MorseText(label = stringResource(R.string.morse_code), value = state.morse)
            AssistChip(
                onClick = ::addLocation,
                enabled = !state.sending && !state.locating,
                label = { Text(stringResource(if (state.locating) R.string.send_locating else R.string.send_add_location)) },
                leadingIcon = {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize))
                },
            )
            val problem = when {
                locationDenied -> R.string.send_location_permission
                state.locationProblem == LocationProblem.UNAVAILABLE -> R.string.send_location_unavailable
                state.locationProblem == LocationProblem.NO_ROOM -> R.string.send_location_no_room
                else -> null
            }
            if (problem != null) {
                Text(stringResource(problem), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (locationDenied) {
                TextButton(onClick = { context.startActivity(appSettingsIntent(context.packageName)) }) {
                    Text(stringResource(R.string.receive_open_settings))
                }
            }
        }

        QuickMessageCard(
            messages = quickMessages,
            enabled = !state.sending,
            canAdd = QuickMessages.canAdd(quickMessages, state.text),
            onUse = onTextChange,
            onAdd = { onAddQuickMessage(state.text) },
            onRemove = onRemoveQuickMessage,
        )

        SectionCard(title = stringResource(R.string.send_with)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Channel.entries.forEach { channel ->
                    val selected = channel in state.channels
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleChannel(channel) },
                        enabled = !state.sending,
                        label = { Text(stringResource(channelLabels.getValue(channel))) },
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
                stringResource(R.string.send_settings_summary, settings.wpm, settings.toneHz),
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
        title = stringResource(R.string.quick_title),
        action = {
            if (messages.isNotEmpty()) {
                TextButton(onClick = { wantsEditing = !editing }, enabled = enabled) { Text(stringResource(if (editing) R.string.quick_done else R.string.quick_edit)) }
            }
        },
    ) {
        if (editing) {
            Text(stringResource(R.string.quick_remove_hint), style = MaterialTheme.typography.bodySmall)
        } else if (messages.isEmpty()) {
            Text(stringResource(R.string.quick_empty_hint), style = MaterialTheme.typography.bodySmall)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            messages.forEach { message ->
                val label: @Composable () -> Unit = {
                    Text(message, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
                }
                val removeLabel = stringResource(R.string.quick_remove, message)
                if (editing) {
                    InputChip(
                        selected = false,
                        onClick = { onRemove(message) },
                        label = label,
                        trailingIcon = {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(InputChipDefaults.IconSize))
                        },
                        modifier = Modifier.semantics { contentDescription = removeLabel },
                    )
                } else {
                    SuggestionChip(onClick = { onUse(message) }, enabled = enabled, label = label)
                }
            }
            if (!editing && canAdd) {
                AssistChip(
                    onClick = onAdd,
                    enabled = enabled,
                    label = { Text(stringResource(R.string.quick_save)) },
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
