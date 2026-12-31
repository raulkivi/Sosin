package io.github.raulkivi.sosin

import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.raulkivi.sosin.core.Alphabets
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.receive.MicrophoneLevelSource
import io.github.raulkivi.sosin.receive.ReceiveViewModel
import io.github.raulkivi.sosin.send.Channel
import io.github.raulkivi.sosin.send.SendViewModel
import io.github.raulkivi.sosin.send.ToneTransmitter
import io.github.raulkivi.sosin.send.TorchTransmitter
import io.github.raulkivi.sosin.send.VibrationTransmitter
import io.github.raulkivi.sosin.ui.ReceiveScreen
import io.github.raulkivi.sosin.ui.SendScreen

class MainActivity : ComponentActivity() {

    /** Composition root: the only place that knows which concrete implementations are used. */
    private val viewModelFactory = viewModelFactory {
        val codec = MorseCodec(Alphabets.internationalWithEstonian)
        initializer {
            SendViewModel(
                codec,
                mapOf(
                    Channel.TORCH to TorchTransmitter(applicationContext.getSystemService(CameraManager::class.java)),
                    Channel.SOUND to ToneTransmitter(),
                    Channel.VIBRATION to VibrationTransmitter(
                        applicationContext.getSystemService(VibratorManager::class.java).defaultVibrator,
                    ),
                ),
            )
        }
        initializer { ReceiveViewModel(codec, MicrophoneLevelSource()) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SosinTheme {
                SosinApp(
                    sendViewModel = viewModel(factory = viewModelFactory),
                    receiveViewModel = viewModel(factory = viewModelFactory),
                )
            }
        }
    }
}

@Composable
private fun SosinTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
        content = content,
    )
}

private enum class Tab(val label: String, val symbol: String) {
    SEND("Send", "·–"),
    RECEIVE("Receive", "–·"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SosinApp(sendViewModel: SendViewModel, receiveViewModel: ReceiveViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.SEND) }
    val sendState by sendViewModel.state.collectAsStateWithLifecycle()
    val receiveState by receiveViewModel.state.collectAsStateWithLifecycle()

    fun select(newTab: Tab) {
        // The flashlight and the camera cannot be used at once, and hearing our own beeps is pointless.
        if (newTab == Tab.SEND) receiveViewModel.stop() else sendViewModel.stop()
        tab = newTab
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Sosin · Morse") }) },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach {
                    NavigationBarItem(
                        selected = tab == it,
                        onClick = { select(it) },
                        icon = { Text(it.symbol, style = MaterialTheme.typography.titleLarge) },
                        label = { Text(it.label) },
                    )
                }
            }
        },
    ) { padding ->
        when (tab) {
            Tab.SEND -> SendScreen(
                state = sendState,
                onTextChange = sendViewModel::onTextChange,
                onToggleChannel = sendViewModel::toggleChannel,
                onWpmChange = sendViewModel::onWpmChange,
                onSend = sendViewModel::send,
                onStop = sendViewModel::stop,
                modifier = Modifier.padding(padding),
            )
            Tab.RECEIVE -> ReceiveScreen(
                state = receiveState,
                onSelectSource = receiveViewModel::selectSource,
                onStart = receiveViewModel::start,
                onStop = receiveViewModel::stop,
                onClear = receiveViewModel::clear,
                onCameraLevel = receiveViewModel::onCameraLevel,
                modifier = Modifier.padding(padding),
            )
        }
    }
}
