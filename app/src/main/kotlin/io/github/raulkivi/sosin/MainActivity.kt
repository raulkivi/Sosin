package io.github.raulkivi.sosin

import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Bundle
import io.github.raulkivi.sosin.location.SystemLocationSource
import android.location.LocationManager
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import io.github.raulkivi.sosin.ui.LocalHaptics
import io.github.raulkivi.sosin.ui.ViewHaptics
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.raulkivi.sosin.core.Alphabets
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.history.AesGcmTextCipher
import io.github.raulkivi.sosin.history.EncryptedTextStorage
import io.github.raulkivi.sosin.history.HistoryRepository
import io.github.raulkivi.sosin.history.HistoryViewModel
import io.github.raulkivi.sosin.history.KeystoreKey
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
import io.github.raulkivi.sosin.ui.SosinApp
import io.github.raulkivi.sosin.ui.SosinTheme
import io.github.raulkivi.sosin.settings.SharedPreferencesSettingsRepository

class MainActivity : ComponentActivity() {

    /** Composition root: the only place that knows which concrete implementations are used. */
    private val viewModelFactory = viewModelFactory {
        val codec = MorseCodec(Alphabets.internationalWithEstonian)
        val settingsRepository: SettingsRepository by lazy {
            SharedPreferencesSettingsRepository(applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE))
        }
        val toneHz = { settingsRepository.settings.value.toneHz.toDouble() }
        val messages by lazy { applicationContext.getSharedPreferences("messages", Context.MODE_PRIVATE) }
        // Messages are stored encrypted; the key stays in the Android Keystore.
        val messageCipher by lazy { AesGcmTextCipher(KeystoreKey("messages")) }
        val encrypted = { key: String -> EncryptedTextStorage(SharedPreferencesTextStorage(messages, key), messageCipher) }
        val historyRepository: HistoryRepository by lazy {
            StoredHistoryRepository(encrypted("history"), System::currentTimeMillis)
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
                SystemLocationSource(applicationContext.getSystemService(LocationManager::class.java)),
            )
        }
        initializer { ReceiveViewModel(codec, MicrophoneLevelSource(frequency = toneHz), settingsRepository.settings, historyRepository) }
        initializer { SettingsViewModel(settingsRepository, ToneTransmitter(toneHz)) }
        initializer { HistoryViewModel(historyRepository) }
        initializer { QuickMessagesViewModel(StoredQuickMessageRepository(encrypted("quick_messages"))) }
    }

    private val receiveViewModel: ReceiveViewModel by viewModels { viewModelFactory }

    /** The microphone and camera are used only while the app is on screen. */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) receiveViewModel.stop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Messages are not shown when flipping through recent apps; taking a screenshot stays possible.
        setRecentsScreenshotEnabled(false)
        enableEdgeToEdge()
        setContent {
            val view = LocalView.current
            CompositionLocalProvider(LocalHaptics provides remember(view) { ViewHaptics(view) }) {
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
}
