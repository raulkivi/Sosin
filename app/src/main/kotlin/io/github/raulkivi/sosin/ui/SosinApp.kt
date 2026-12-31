package io.github.raulkivi.sosin.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import io.github.raulkivi.sosin.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.raulkivi.sosin.history.HistoryViewModel
import io.github.raulkivi.sosin.history.QuickMessagesViewModel
import io.github.raulkivi.sosin.receive.ReceiveViewModel
import io.github.raulkivi.sosin.send.SendViewModel
import io.github.raulkivi.sosin.settings.SettingsViewModel
import kotlinx.coroutines.launch

/** The colours follow the phone's own palette (wallpaper colours) and its light or dark mode. */
@Composable
fun SosinTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
        content = content,
    )
}

/** An arrow into a tray: something arriving. */
private val ReceiveIcon: ImageVector = materialIcon(name = "Receive") {
    materialPath {
        moveTo(19f, 9f)
        horizontalLineToRelative(-4f)
        verticalLineTo(3f)
        horizontalLineTo(9f)
        verticalLineToRelative(6f)
        horizontalLineTo(5f)
        lineToRelative(7f, 7f)
        lineToRelative(7f, -7f)
        close()
        moveTo(5f, 18f)
        verticalLineToRelative(2f)
        horizontalLineToRelative(14f)
        verticalLineToRelative(-2f)
        horizontalLineTo(5f)
        close()
    }
}

private enum class Tab(@StringRes val label: Int, val icon: ImageVector) {
    SEND(R.string.tab_send, Icons.AutoMirrored.Filled.Send),
    RECEIVE(R.string.tab_receive, ReceiveIcon),
    HISTORY(R.string.tab_history, Icons.AutoMirrored.Filled.List),
}

/** Below this height (a phone on its side) the large title would leave too little room for content. */
private const val LARGE_TITLE_MIN_HEIGHT_DP = 480

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SosinApp(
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
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val undoLabel = stringResource(R.string.action_undo)
    val messageDeleted = stringResource(R.string.history_message_deleted)
    val historyCleared = stringResource(R.string.history_cleared)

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

    /** Removing from the history is never final at once: a bar offers to take it back. */
    fun offerUndo(message: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, actionLabel = undoLabel, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) historyViewModel.undo()
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    val background = screenBackground()
    val largeTitle = LocalConfiguration.current.screenHeightDp >= LARGE_TITLE_MIN_HEIGHT_DP
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val barColors = TopAppBarDefaults.largeTopAppBarColors(containerColor = background, scrolledContainerColor = background)
    val title: @Composable () -> Unit = { Text(stringResource(if (showSettings) R.string.settings_title else tab.label)) }
    val navigationIcon: @Composable () -> Unit = {
        if (showSettings) {
            IconButton(onClick = { showSettings = false }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
        }
    }
    val actions: @Composable () -> Unit = {
        if (!showSettings) {
            IconButton(onClick = ::openSettings) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
            }
        }
    }

    Scaffold(
        modifier = if (largeTitle) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier,
        containerColor = background,
        topBar = {
            // The large title pushes the content down towards the thumb and shrinks when the content is scrolled.
            if (largeTitle) {
                LargeTopAppBar(
                    title = title,
                    navigationIcon = navigationIcon,
                    actions = { actions() },
                    scrollBehavior = scrollBehavior,
                    colors = barColors,
                )
            } else {
                TopAppBar(title = title, navigationIcon = navigationIcon, actions = { actions() }, colors = barColors)
            }
        },
        bottomBar = {
            if (!showSettings) {
                NavigationBar {
                    Tab.entries.forEach {
                        NavigationBarItem(
                            selected = tab == it,
                            onClick = { select(it) },
                            icon = { Icon(it.icon, contentDescription = null) },
                            label = { Text(stringResource(it.label)) },
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // With the keyboard open, the content (and its bottom actions) ends at the keyboard instead of hiding under it.
        val screen = Modifier.padding(padding).consumeWindowInsets(padding).imePadding()
        when {
            showSettings -> SettingsScreen(
                settings = settings,
                onWpmChange = settingsViewModel::onWpmChange,
                onToneHzChange = settingsViewModel::onToneHzChange,
                onReset = settingsViewModel::resetToDefaults,
                testTone = testTone,
                onPlayTestTone = settingsViewModel::playTestTone,
                onStopTestTone = settingsViewModel::stopTestTone,
                modifier = screen,
            )
            tab == Tab.SEND -> SendScreen(
                state = sendState,
                settings = settings,
                onTextChange = sendViewModel::onTextChange,
                onToggleChannel = sendViewModel::toggleChannel,
                onSend = sendViewModel::send,
                onStop = sendViewModel::stop,
                onAddLocation = sendViewModel::addLocation,
                quickMessages = quickMessages,
                onAddQuickMessage = quickMessagesViewModel::add,
                onRemoveQuickMessage = quickMessagesViewModel::remove,
                modifier = screen,
            )
            tab == Tab.HISTORY -> HistoryScreen(
                entries = history,
                onUse = { useMessage(it.text) },
                onDelete = {
                    historyViewModel.delete(it)
                    offerUndo(messageDeleted)
                },
                onClear = {
                    historyViewModel.clear()
                    offerUndo(historyCleared)
                },
                modifier = screen,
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
                modifier = screen,
            )
        }
    }
}
