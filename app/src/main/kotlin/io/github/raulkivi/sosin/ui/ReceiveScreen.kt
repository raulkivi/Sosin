package io.github.raulkivi.sosin.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.raulkivi.sosin.R
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.raulkivi.sosin.receive.LevelSample
import io.github.raulkivi.sosin.receive.ReceiveSource
import io.github.raulkivi.sosin.receive.ReceiveUiState
import io.github.raulkivi.sosin.receive.SignalMeter
import io.github.raulkivi.sosin.settings.MorseSettings

private val sourceLabels = mapOf(
    ReceiveSource.MICROPHONE to R.string.source_microphone,
    ReceiveSource.CAMERA to R.string.source_camera,
)

private val sourceIcons = mapOf(
    ReceiveSource.MICROPHONE to SosinIcons.Microphone,
    ReceiveSource.CAMERA to SosinIcons.Camera,
)

private val ReceiveSource.permission
    get() = when (this) {
        ReceiveSource.MICROPHONE -> Manifest.permission.RECORD_AUDIO
        ReceiveSource.CAMERA -> Manifest.permission.CAMERA
    }

@Composable
fun ReceiveScreen(
    state: ReceiveUiState,
    settings: MorseSettings,
    onSelectSource: (ReceiveSource) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onClear: () -> Unit,
    onCameraLevel: (LevelSample) -> Unit,
    meter: () -> SignalMeter,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) onStart()
    }
    KeepScreenOn(state.listening)

    fun listen() {
        val permission = state.source.permission
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            permissionDenied = false
            onStart()
        } else {
            permissionLauncher.launch(permission)
        }
    }

    ActionScreen(
        modifier = modifier,
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton(stringResource(R.string.receive_clear), onClear, Modifier.weight(2f), enabled = state.morse.isNotEmpty())
                if (state.listening) {
                    StopButton(stringResource(R.string.receive_stop), onStop, Modifier.weight(3f))
                } else {
                    PrimaryButton(stringResource(R.string.receive_listen), ::listen, Modifier.weight(3f))
                }
            }
        },
    ) {
        // The result comes first: it is what the screen is for.
        SectionCard(title = stringResource(R.string.receive_result_title), action = { if (state.listening) ListeningDot() }) {
            SelectionContainer {
                Text(
                    state.text.ifEmpty { stringResource(if (state.listening) R.string.receive_listening else R.string.receive_nothing) },
                    style = if (state.text.isEmpty()) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displaySmall,
                    color = if (state.text.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    // A screen reader announces the text as it arrives.
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            MorseMarks(state.morse)
            state.position?.let { OpenInMapChip(it) }
        }

        if (permissionDenied) {
            SectionCard {
                Text(
                    stringResource(
                        if (state.source == ReceiveSource.CAMERA) R.string.receive_permission_camera else R.string.receive_permission_microphone,
                    ),
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = { context.startActivity(appSettingsIntent(context.packageName)) }) { Text(stringResource(R.string.receive_open_settings)) }
            }
        }

        if (state.listening && state.source == ReceiveSource.CAMERA) {
            CameraLevelPreview(
                onLevel = onCameraLevel,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(CARD_CORNER)),
            )
            Text(
                stringResource(R.string.receive_camera_hint),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (state.listening) {
            SectionCard(title = stringResource(R.string.receive_signal_title), action = { SignalIndicator(state.signalOn) }) {
                SignalMeterBar(meter)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.receive_with),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReceiveSource.entries.forEach { source ->
                    ChoiceTile(
                        label = stringResource(sourceLabels.getValue(source)),
                        icon = sourceIcons.getValue(source),
                        selected = state.source == source,
                        onClick = { onSelectSource(source) },
                        role = Role.RadioButton,
                        stacked = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                if (state.source == ReceiveSource.MICROPHONE) {
                    toneDescription(state.detectedToneHz, settings.toneHz)
                } else {
                    stringResource(R.string.receive_camera_description)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A lit dot next to the card title while the app is listening. */
@Composable
private fun ListeningDot() {
    Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
}

@Composable
private fun toneDescription(detectedHz: Int?, configuredHz: Int): String {
    val range = stringResource(R.string.tone_range, MorseSettings.TONE_HZ_RANGE.first, MorseSettings.TONE_HZ_RANGE.last)
    return when (detectedHz) {
        null -> stringResource(R.string.receive_tone_auto, range, configuredHz)
        configuredHz -> stringResource(R.string.receive_tone_listening, detectedHz, range)
        else -> stringResource(R.string.receive_tone_found, detectedHz, configuredHz)
    }
}

@Composable
private fun SignalIndicator(on: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        )
        Text(stringResource(if (on) R.string.signal_on else R.string.signal_waiting), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}
