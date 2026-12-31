package io.github.raulkivi.sosin

import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import io.github.raulkivi.sosin.history.HistoryRepository
import io.github.raulkivi.sosin.history.HistoryViewModel
import io.github.raulkivi.sosin.history.QuickMessagesViewModel
import io.github.raulkivi.sosin.history.SharedPreferencesTextStorage
import io.github.raulkivi.sosin.history.StoredHistoryRepository
import io.github.raulkivi.sosin.history.StoredQuickMessageRepository
import io.github.raulkivi.sosin.receive.MicrophoneLevelSource
import io.github.raulkivi.sosin.receive.ReceiveViewModel
import io.github.raulkivi.sosin.send.Channel
import io.github.raulkivi.sosin.send.SendViewModel
import io.github.raulkivi.sosin.send.ToneTransmitter
import io.github.raulkivi.sosin.send.TorchTransmitter
import io.github.raulkivi.sosin.send.VibrationTransmitter
import io.github.raulkivi.sosin.settings.SettingsRepository
import io.github.raulkivi.sosin.settings.SettingsViewModel
import io.github.raulkivi.sosin.settings.SharedPreferencesSettingsRepository
import io.github.raulkivi.sosin.ui.HistoryScreen
import io.github.raulkivi.sosin.ui.ReceiveScreen
import io.github.raulkivi.sosin.ui.SendScreen
import io.github.raulkivi.sosin.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    /** Composition root: the only place that knows which concrete implementations are used. */
    private val viewModelFactory = viewModelFactory {
        val codec = MorseCodec(Alphabets.internationalWithEstonian)
        val settingsRepository: SettingsRepository by lazy {
            SharedPreferencesSettingsRepository(applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE))
        }
        val toneHz = { settingsRepository.settings.value.toneHz.toDouble() }
        val messages by lazy { applicationContext.getSharedPreferences("messages", Context.MODE_PRIVATE) }
        val historyRepository: HistoryRepository by lazy {
            StoredHistoryRepository(SharedPreferencesTextStorage(messages, "history"), System::currentTimeMillis)
        }
        initializer {
            SendViewModel(
                codec,
                mapOf(
                    Channel.TORCH to TorchTransmitter(applicationContext.getSystemService(CameraManager::class.java)),
                    Channel.SOUND to ToneTransmitter(toneHz),
                    Channel.VIBRATION to VibrationTransmitter(
                        applicationContext.getSystemService(VibratorManager::class.java).defaultVibrator,
                    ),
                ),
                settingsRepository.settings,
                historyRepository,
            )
        }
        initializer { ReceiveViewModel(codec, MicrophoneLevelSource(frequency = toneHz), settingsRepository.settings, historyRepository) }
        initializer { SettingsViewModel(settingsRepository, ToneTransmitter(toneHz)) }
        initializer { HistoryViewModel(historyRepository) }
        initializer { QuickMessagesViewModel(StoredQuickMessageRepository(SharedPreferencesTextStorage(messages, "quick_messages"))) }
    }

    private val receiveViewModel: ReceiveViewModel by viewModels { viewModelFactory }

    /** The microphone and camera are used only while the app is on screen. */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) receiveViewModel.stop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SosinTheme {
                SosinApp(
                    sendViewModel = viewModel(factory = viewModelFactory),
                    receiveViewModel = receiveViewModel,
                    settingsViewModel = viewModel(factory = viewModelFactory),
                    historyViewModel = viewModel(factory = viewModelFactory),
                    quickMessagesViewModel = viewModel(factory = viewModelFactory),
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
    HISTORY("History", "≡"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SosinApp(
    sendViewModel: SendViewModel,
    receiveViewModel: ReceiveViewModel,
    settingsViewModel: SettingsViewModel,
    historyViewModel: HistoryViewModel,
    quickMessagesViewModel: QuickMessagesViewModel,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.SEND) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val sendState by sendViewModel.state.collectAsStateWithLifecycle()
    val receiveState by receiveViewModel.state.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val testTone by settingsViewModel.testTone.collectAsStateWithLifecycle()
    val signalMeter = receiveViewModel.meter.collectAsStateWithLifecycle() // read only where it is drawn
    val history by historyViewModel.entries.collectAsStateWithLifecycle()
    val quickMessages by quickMessagesViewModel.messages.collectAsStateWithLifecycle()

    fun select(newTab: Tab) {
        // The flashlight and the camera cannot be used at once, and hearing our own beeps is pointless.
        if (newTab != Tab.RECEIVE) receiveViewModel.stop()
        if (newTab != Tab.SEND) sendViewModel.stop()
        tab = newTab
    }

    fun useMessage(text: String) {
        sendViewModel.onTextChange(text)
        select(Tab.SEND)
    }

    fun openSettings() {
        // New settings apply from the next transmission or listening session, so end the current one.
        sendViewModel.stop()
        receiveViewModel.stop()
        showSettings = true
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    Scaffold(
        topBar = {
            if (showSettings) {
                TopAppBar(
                    title = { Text("Settings") },
                    navigationIcon = {
                        IconButton(onClick = { showSettings = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                )
            } else {
                TopAppBar(
                    title = { Text("Sosin · Morse") },
                    actions = {
                        IconButton(onClick = ::openSettings) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (!showSettings) {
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
            }
        },
    ) { padding ->
        when {
            showSettings -> SettingsScreen(
                settings = settings,
                onWpmChange = settingsViewModel::onWpmChange,
                onToneHzChange = settingsViewModel::onToneHzChange,
                onReset = settingsViewModel::resetToDefaults,
                testTone = testTone,
                onPlayTestTone = settingsViewModel::playTestTone,
                onStopTestTone = settingsViewModel::stopTestTone,
                modifier = Modifier.padding(padding),
            )
            tab == Tab.SEND -> SendScreen(
                state = sendState,
                settings = settings,
                onTextChange = sendViewModel::onTextChange,
                onToggleChannel = sendViewModel::toggleChannel,
                onSend = sendViewModel::send,
                onStop = sendViewModel::stop,
                quickMessages = quickMessages,
                onAddQuickMessage = quickMessagesViewModel::add,
                onRemoveQuickMessage = quickMessagesViewModel::remove,
                modifier = Modifier.padding(padding),
            )
            tab == Tab.HISTORY -> HistoryScreen(
                entries = history,
                onUse = { useMessage(it.text) },
                onDelete = historyViewModel::delete,
                onClear = historyViewModel::clear,
                modifier = Modifier.padding(padding),
            )
            else -> ReceiveScreen(
                state = receiveState,
                settings = settings,
                onSelectSource = receiveViewModel::selectSource,
                onStart = receiveViewModel::start,
                onStop = receiveViewModel::stop,
                onClear = receiveViewModel::clear,
                onCameraLevel = receiveViewModel::onCameraLevel,
                meter = { signalMeter.value },
                modifier = Modifier.padding(padding),
            )
        }
    }
}
