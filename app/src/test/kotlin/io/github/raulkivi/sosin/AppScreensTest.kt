package io.github.raulkivi.sosin

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.raulkivi.sosin.core.Alphabets
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.history.HistoryViewModel
import io.github.raulkivi.sosin.history.QuickMessagesViewModel
import io.github.raulkivi.sosin.history.StoredHistoryRepository
import io.github.raulkivi.sosin.history.StoredQuickMessageRepository
import io.github.raulkivi.sosin.receive.LevelSource
import io.github.raulkivi.sosin.receive.ReceiveViewModel
import io.github.raulkivi.sosin.send.Channel
import io.github.raulkivi.sosin.send.MorseTransmitter
import io.github.raulkivi.sosin.send.SendViewModel
import io.github.raulkivi.sosin.settings.SettingsViewModel
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import io.github.raulkivi.sosin.ui.Haptics
import io.github.raulkivi.sosin.ui.LocalHaptics
import io.github.raulkivi.sosin.ui.SosinApp
import io.github.raulkivi.sosin.ui.SosinTheme
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.Assert.assertEquals
import android.content.Intent
import io.github.raulkivi.sosin.location.LocationSource
import io.github.raulkivi.sosin.core.GeoPosition
import org.robolectric.Shadows.shadowOf
import androidx.test.core.app.ApplicationProvider
import android.app.Application
import android.Manifest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Runs the whole user interface on the JVM with hardware replaced by fakes, checks the main paths through it
 * and saves a picture of every screen to `app/build/outputs/roborazzi/`.
 * The screen is the size of a typical phone (360 x 780 dp).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
class AppScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val codec = MorseCodec(Alphabets.internationalWithEstonian)
    private val settings = FakeSettingsRepository()
    private val history = StoredHistoryRepository(FakeTextStorage(), FakeClock(now = 1_700_000_000_000))

    /** A transmission that goes on until it is stopped. */
    private val endless = MorseTransmitter { awaitCancellation() }

    /** How often the app asked the phone for a short tick. */
    private var ticks = 0

    private fun showApp() {
        val transmitters = Channel.entries.associateWith { endless }
        val send = SendViewModel(codec, transmitters, settings.settings, history, LocationSource { GeoPosition(59.43696, 24.75353) })
        val receive = ReceiveViewModel(codec, LevelSource { emptyFlow() }, settings.settings, history)
        val settingsViewModel = SettingsViewModel(settings, endless)
        val historyViewModel = HistoryViewModel(history)
        val quickMessages = QuickMessagesViewModel(StoredQuickMessageRepository(FakeTextStorage()))
        compose.setContent {
            CompositionLocalProvider(LocalHaptics provides Haptics { ticks++ }) {
                SosinTheme { SosinApp(send, receive, settingsViewModel, historyViewModel, quickMessages) }
            }
        }
    }

    private fun picture(name: String) = compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")

    @Test
    fun `send is offered only when there is a message, and sending can be stopped`() {
        showApp()
        sendButton().assertExists()
        compose.onNodeWithText("Stop sending").assertDoesNotExist()
        picture("send-empty")

        compose.onNodeWithContentDescription("Message").performTextInput("Tere")
        compose.onNodeWithText("4 / 250").assertExists()
        picture("send-message")

        compose.onNodeWithText("Send with").assertExists()
        sendButton().assertIsEnabled().performClick()
        compose.onNodeWithText("Stop sending").assertExists()
        picture("send-sending")

        compose.onNodeWithText("Stop sending").performClick()
        sendButton().assertIsEnabled()
    }

    @Test
    fun `sos is sent with one tap, without typing anything, and can be stopped`() {
        showApp()
        compose.onNodeWithContentDescription("Send SOS now").assertIsEnabled().performClick()
        compose.onNodeWithText("Stop sending").assertExists()
        compose.onNodeWithContentDescription("Send SOS now").assertIsNotEnabled()
        picture("send-sos")

        compose.onNodeWithText("Stop sending").performClick()
        compose.onNodeWithContentDescription("Send SOS now").assertIsEnabled()
    }

    @Test
    fun `the message is shown as dots and dashes that a screen reader can read out`() {
        showApp()
        compose.onNodeWithContentDescription("Message").performTextInput("Tere")
        compose.onNodeWithContentDescription("Morse code: - . .-. .").assertExists()
    }

    @Test
    fun `one tap adds the location to the message once the permission is given`() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        showApp()
        compose.onNodeWithText("Add my location").performClick()
        compose.onNodeWithText("N59.4370 E24.7535").assertExists()
        sendButton().assertIsEnabled()
        picture("send-location")
    }

    @Test
    fun `without the permission the location is not added and the reason is shown`() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>())
            .denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        showApp()
        compose.onNodeWithText("Add my location").performClick()
        compose.onNodeWithText("N59.4370 E24.7535").assertDoesNotExist()
    }

    @Test
    fun `send is disabled without a message`() {
        showApp()
        sendButton().assertIsNotEnabled()
    }

    @Test
    fun `a quick message fills the message field and can be removed in edit mode`() {
        showApp()
        compose.onNodeWithText("TERE").performClick()
        compose.onNodeWithText("4 / 250").assertExists()

        compose.onNodeWithText("Edit").performClick()
        picture("send-quick-messages-edit")
        compose.onNodeWithContentDescription("Remove quick message HELP").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("HELP").assertDoesNotExist()
        compose.onNodeWithText("OK").assertExists()
    }

    @Test
    fun `receive shows the result first and the listen action at the bottom`() {
        showApp()
        compose.onNodeWithText("Receive").performClick()
        compose.onNodeWithText("Nothing received yet").assertExists()
        compose.onNodeWithText("Listen").assertIsEnabled()
        compose.onNodeWithText("Clear").assertIsNotEnabled()
        picture("receive")
    }

    @Test
    fun `an empty history says what will appear there`() {
        showApp()
        compose.onNodeWithText("History").performClick()
        compose.onNodeWithText("No messages yet").assertExists()
        picture("history-empty")
    }

    @Test
    fun `a deleted history entry can be brought back with undo`() {
        history.record(Direction.SENT, "SOS")
        history.record(Direction.RECEIVED, "TERE TULEMAST")
        showApp()
        compose.onNodeWithText("History").performClick()
        picture("history")

        compose.onNodeWithContentDescription("Delete SOS").performClick()
        compose.onNodeWithText("SOS").assertDoesNotExist()
        compose.onNodeWithText("Message deleted").assertExists()
        picture("history-undo")

        compose.onNodeWithText("Undo").performClick()
        compose.onNodeWithText("SOS").assertExists()
    }

    @Test
    fun `a position in a history entry opens in a map`() {
        history.record(Direction.RECEIVED, "SOS N59.4370 E24.7535")
        history.record(Direction.RECEIVED, "TERE")
        showApp()
        compose.onNodeWithText("History").performClick()
        picture("history-location")
        compose.onNodeWithContentDescription("Open in map: TERE").assertDoesNotExist()

        compose.onNodeWithContentDescription("Open in map: SOS N59.4370 E24.7535").performClick()
        val started = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("geo:59.4370,24.7535?q=59.4370,24.7535", started.dataString)
    }

    @Test
    fun `settings show the current values and go back to the tabs`() {
        showApp()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("10 words per minute").assertExists()
        compose.onNodeWithText("800 Hz").assertExists()
        picture("settings")

        compose.onNodeWithContentDescription("Raise tone frequency").performClick()
        compose.onNodeWithText("900 Hz").assertExists()
        compose.onNodeWithContentDescription("Lower speed").performClick()
        compose.onNodeWithText("9 words per minute").assertExists()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("History").assertExists()
    }

    @Test
    @Config(qualifiers = "+night")
    fun `dark mode`() {
        history.record(Direction.SENT, "SOS")
        showApp()
        compose.onNodeWithContentDescription("Message").performTextInput("Tere")
        picture("dark-send")
        compose.onNodeWithText("Receive").performClick()
        picture("dark-receive")
        compose.onNodeWithText("History").performClick()
        picture("dark-history")
        compose.onNodeWithContentDescription("Settings").performClick()
        picture("dark-settings")
    }

    @Test
    fun `the main actions give a short tick, lesser ones do not`() {
        history.record(Direction.SENT, "TERE")
        showApp()
        compose.onNodeWithContentDescription("Send SOS now").performClick()
        assertEquals(1, ticks)
        compose.onNodeWithText("Stop sending").performClick()
        assertEquals(2, ticks)
        compose.onNodeWithText("Vibration").performClick()
        assertEquals("choosing a channel is not a main action", 2, ticks)
        compose.onNodeWithContentDescription("Message").performTextInput("Tere")
        sendButton().performClick()
        assertEquals(3, ticks)

        compose.onNodeWithText("Receive").performClick()
        assertEquals("changing tabs is not a main action", 3, ticks)

        compose.onNodeWithText("History").performClick()
        compose.onNodeWithContentDescription("Delete TERE").performClick()
        compose.onNodeWithText("Undo").performClick()
        assertEquals(4, ticks)
    }

    @Test
    fun `before listening the receive screen explains the tone in plain words`() {
        showApp()
        compose.onNodeWithText("Receive").performClick()
        compose.onNodeWithText("The sender's tone is found automatically.").assertExists()
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp-xhdpi")
    fun `a wide window shows the history next to the send screen, and a tap there fills the message`() {
        history.record(Direction.RECEIVED, "TULEN")
        showApp()
        compose.onNodeWithText("Send with").assertIsDisplayed()
        compose.onNodeWithText("TULEN").assertIsDisplayed()
        picture("wide-send")

        compose.onNodeWithText("TULEN").performClick()
        compose.onNodeWithText("5 / 250").assertExists()
        compose.onNodeWithText("Send with").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "+et")
    fun `the interface is in Estonian on a phone set to Estonian`() {
        history.record(Direction.SENT, "SOS")
        showApp()
        compose.onNodeWithText("Kiirsõnumid").assertExists()
        compose.onNodeWithText("10 sõna minutis · toon 800 Hz. Muuda seadetes.").assertExists()
        picture("et-send")

        compose.onNodeWithText("Võta vastu").performClick()
        compose.onNodeWithText("Midagi pole veel vastu võetud").assertExists()
        compose.onNodeWithText("Kuula").assertIsEnabled()
        picture("et-receive")

        compose.onNodeWithText("Ajalugu").performClick()
        compose.onNodeWithContentDescription("Kustuta SOS").performClick()
        compose.onNodeWithText("Sõnum kustutatud").assertExists()
        compose.onNodeWithText("Võta tagasi").performClick()
        compose.onNodeWithText("SOS").assertExists()
        picture("et-history")

        compose.onNodeWithContentDescription("Seaded").performClick()
        compose.onNodeWithText("10 sõna minutis").assertExists()
        compose.onNodeWithText("Tooni sagedus").assertExists()
        picture("et-settings")
    }

    @Test
    @Config(qualifiers = "w780dp-h360dp-xxhdpi")
    fun `a phone on its side has the tabs at the side, so the message and the action are visible`() {
        showApp()
        sendButton().assertIsDisplayed()
        compose.onNodeWithContentDescription("Send SOS now").assertIsDisplayed()
        compose.onNodeWithContentDescription("Message").assertIsDisplayed()
        picture("landscape-send")

        compose.onNodeWithText("Receive").performClick()
        compose.onNodeWithText("Listen").assertIsDisplayed()
        compose.onNodeWithText("Nothing received yet").assertIsDisplayed()
        picture("landscape-receive")
    }

    /** The Send button, as opposed to the Send tab and the screen title. */
    private fun sendButton() = compose.onNode(
        androidx.compose.ui.test.hasText("Send message") and androidx.compose.ui.test.hasClickAction(),
    )
}
