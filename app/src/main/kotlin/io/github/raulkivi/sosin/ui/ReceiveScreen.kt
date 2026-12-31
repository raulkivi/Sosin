package io.github.raulkivi.sosin.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    ReceiveSource.MICROPHONE to "Microphone",
    ReceiveSource.CAMERA to "Camera",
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
                SecondaryButton("Clear", onClear, Modifier.weight(1f), enabled = state.morse.isNotEmpty())
                if (state.listening) {
                    PrimaryButton("Stop listening", onStop, Modifier.weight(2f))
                } else {
                    PrimaryButton("Listen", ::listen, Modifier.weight(2f))
                }
            }
        },
    ) {
        // The result comes first: it is what the screen is for.
        SectionCard(title = "Received message") {
            SelectionContainer {
                Text(
                    state.text.ifEmpty { if (state.listening) "Listening…" else "Nothing received yet" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (state.text.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    // A screen reader announces the text as it arrives.
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            MorseText(label = "Morse code", value = state.morse)
        }

        if (permissionDenied) {
            SectionCard {
                Text(
                    "Sosin needs permission to use the ${if (state.source == ReceiveSource.CAMERA) "camera" else "microphone"} " +
                        "to receive this way. You can allow it in the app's settings.",
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = { context.startActivity(appSettingsIntent(context.packageName)) }) { Text("Open app settings") }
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
                "Hold the phone still with the flashing light anywhere in the picture. A circle marks the light being read.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (state.listening) {
            SectionCard(title = "Signal", action = { SignalIndicator(state.signalOn) }) {
                SignalMeterBar(meter)
            }
        }

        SectionCard(title = "Receive with") {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ReceiveSource.entries.forEachIndexed { index, source ->
                    SegmentedButton(
                        selected = state.source == source,
                        onClick = { onSelectSource(source) },
                        shape = SegmentedButtonDefaults.itemShape(index, ReceiveSource.entries.size),
                    ) { Text(sourceLabels.getValue(source)) }
                }
            }
            if (state.source == ReceiveSource.MICROPHONE) {
                Text(
                    toneDescription(state.detectedToneHz, settings.toneHz),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "Reads a flashing light with the back camera.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Opens this app's page in the system settings, where a refused permission can be allowed. */
private fun appSettingsIntent(packageName: String) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

private fun toneDescription(detectedHz: Int?, configuredHz: Int): String {
    val range = "${MorseSettings.TONE_HZ_RANGE.first}–${MorseSettings.TONE_HZ_RANGE.last} Hz"
    return when (detectedHz) {
        null -> "The tone is found automatically ($range), starting at $configuredHz Hz (change in Settings)"
        configuredHz -> "Listening at $detectedHz Hz; a tone at another frequency ($range) is found automatically"
        else -> "Found a tone at $detectedHz Hz (your setting is $configuredHz Hz)"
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
        Text(if (on) "Signal" else "Waiting", style = MaterialTheme.typography.labelMedium)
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
