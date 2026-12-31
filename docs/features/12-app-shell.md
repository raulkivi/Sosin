# 12 – App shell: tabs, theme and wiring

## Summary

The app has three tabs, Send, Receive and History, a Settings screen behind the sliders button, its own "Signal" look in light and dark, and
runs on Android 14 or newer.

## Behaviour

- Bottom navigation switches between Send, Receive and History ([15](15-message-history.md)); the selected tab survives rotation.
- Leaving Receive stops listening; leaving Send stops a transmission. (Flashlight and camera cannot be used together, and the phone should not decode its own beeps.)
- Tapping a History entry puts its text into the message field and opens Send.
- The sliders button in the top bar opens Settings ([13](13-settings.md)); the back arrow or the system back gesture returns. Opening Settings stops sending and listening.
- The list of recent apps shows the app without its contents, so messages cannot be read there
  ([threat model](../security/THREAT_MODEL.md#controls-in-place)). Screenshots work as usual.
- The app uses its own colours, not the wallpaper's, and follows the phone's light or dark mode: near-black
  in dark mode for the night, light grey and white in light mode for daylight. In both, amber marks signals
  and main actions and red is for SOS only. Titles and the message are set in
  Space Grotesk (bundled, [SIL Open Font License](../../licenses/SpaceGrotesk-OFL.txt)); other text uses the phone's font.
- Tabs and controls use the app's own line icons: a flash for Send, waves for Receive, a clock for History.
- The launcher icon is a lamp radiating three dots, three dashes and three dots (SOS), amber on near-black.
- **Phone on its side** (window lower than 480 dp and wider than high): the tabs stand at the left edge
  instead of the bottom, so the height is left to the content.
- **Wide window** (840 dp or wider: unfolded phone, tablet): the Send tab shows the history beside it;
  a tap on an entry fills the message. The History tab stays.
- The main actions (SOS, Send message, Stop, Listen, Undo) give a short tick. The phone leaves it out
  when touch feedback is turned off in its settings.
- Layout: a compact page title, content in outlined cards, and each screen's main action fixed at the bottom
  within thumb reach. See [../ux/UX_REVIEW.md](../ux/UX_REVIEW.md).
- The app runs on Android 14 (API 34) and newer and is installable on devices without flash, camera or microphone.

## Implementation

| Responsibility | Code |
|---|---|
| Composition root: which concrete classes are used | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L48) |
| Tabs and mutual exclusion of sending and receiving | [`Tab`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L61), [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L69), [`select`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L93) |
| Reusing a history entry on the Send tab | [`useMessage`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L100) |
| Opening and closing Settings | [`openSettings`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L105) and the top bar in [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L69) |
| Hiding the contents in the list of recent apps | [`MainActivity.onCreate`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L90) |
| Colours, fonts, theme | [`SignalColors`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Theme.kt#L22), [`SosinTheme`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Theme.kt#L160), window: [`themes.xml`](../../app/src/main/res/values/themes.xml) and [`values-night`](../../app/src/main/res/values-night/themes.xml) |
| Arrangement by window size | [`WindowLayout`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/WindowLayout.kt#L10), [`TwoPanes`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L278) |
| Touch feedback | [`Haptics`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Haptics.kt#L8), [`ViewHaptics`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Haptics.kt#L17), provided in [`MainActivity.onCreate`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L90) |
| Icons | [`SosinIcons`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinIcons.kt#L12) |
| Permissions, optional hardware, launcher entry | [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) |
| Supported Android versions, dependencies | [`app/build.gradle.kts`](../../app/build.gradle.kts) |
| Launcher icon | [`ic_launcher_foreground.xml`](../../app/src/main/res/drawable/ic_launcher_foreground.xml) |
| CI build of the APK | [`.github/workflows/build.yml`](../../.github/workflows/build.yml) |

## Tests

- [`WindowLayoutTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/WindowLayoutTest.kt) – when the tabs move to the side and when two panes are shown.
- [`AppScreensTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AppScreensTest.kt) – light and dark mode, the phone on its side,
  the wide window with the history beside Send, and which actions give a tick.
- [`MainActivityTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/MainActivityTest.kt) – the activity starts and turns off
  its picture in the list of recent apps.
- The view models behind the tabs are covered by
  [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt) and [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt)
  and [`HistoryViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/HistoryViewModelTest.kt).

## Changing this feature

- **New tab:** add a value to the `Tab` enum and a branch in `SosinApp` (History was added this way).
- **Swap an implementation** (other transmitter, other alphabet): only `viewModelFactory` changes.
- **Support older Android versions:** lower `minSdk` and replace the API 31+ calls (`VibratorManager`).

## Known limits

- English only.
- The selected channels and receive source are not saved between launches (speed, tone frequency, the history and the quick messages are).
