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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    ReceiveSource.MICROPHONE to "Microphone (beeps)",
    ReceiveSource.CAMERA to "Camera (flashes)",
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ReceiveSource.entries.forEachIndexed { index, source ->
                SegmentedButton(
                    selected = state.source == source,
                    onClick = { onSelectSource(source) },
                    shape = SegmentedButtonDefaults.itemShape(index, ReceiveSource.entries.size),
                ) { Text(sourceLabels.getValue(source)) }
            }
        }

        if (state.listening && state.source == ReceiveSource.CAMERA) {
            CameraLevelPreview(
                onLevel = onCameraLevel,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Text(
                "Hold the phone still with the flashing light anywhere in the picture. A circle marks the light being read.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.listening) {
                OutlinedButton(onClick = onStop) { Text("Stop") }
            } else {
                Button(onClick = {
                    val permission = state.source.permission
                    if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                        permissionDenied = false
                        onStart()
                    } else {
                        permissionLauncher.launch(permission)
                    }
                }) { Text("Listen") }
            }
            OutlinedButton(onClick = onClear, enabled = state.morse.isNotEmpty()) { Text("Clear") }
            if (state.listening) SignalIndicator(state.signalOn)
        }

        if (state.listening) SignalMeterBar(meter)

        if (state.source == ReceiveSource.MICROPHONE) {
            Text(toneDescription(state.detectedToneHz, settings.toneHz), style = MaterialTheme.typography.bodySmall)
        }

        if (permissionDenied) {
            Text(
                "Permission is needed to receive this way. You can grant it in the system settings.",
                color = MaterialTheme.colorScheme.error,
            )
        }

        Column {
            Text("Message", style = MaterialTheme.typography.labelLarge)
            SelectionContainer {
                Text(state.text.ifEmpty { "—" }, style = MaterialTheme.typography.headlineSmall)
            }
        }
        MorseText(label = "Morse", value = state.morse)
    }
}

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
