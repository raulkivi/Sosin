# 12 – App shell: tabs, theme and wiring

## Summary

The app has three tabs, Send, Receive and History, a Settings screen behind the sliders button, its own dark "Signal" look, and
runs on Android 14 or newer.

## Behaviour

- Bottom navigation switches between Send, Receive and History ([15](15-message-history.md)); the selected tab survives rotation.
- Leaving Receive stops listening; leaving Send stops a transmission. (Flashlight and camera cannot be used together, and the phone should not decode its own beeps.)
- Tapping a History entry puts its text into the message field and opens Send.
- The sliders button in the top bar opens Settings ([13](13-settings.md)); the back arrow or the system back gesture returns. Opening Settings stops sending and listening.
- The list of recent apps shows the app without its contents, so messages cannot be read there
  ([threat model](../security/THREAT_MODEL.md#controls-in-place)). Screenshots work as usual.
- The app always uses its own dark colours, whatever the phone's light or dark mode and wallpaper: near-black
  background, amber for signals and main actions, red for SOS only. Titles and the message are set in
  Space Grotesk (bundled, [SIL Open Font License](../../licenses/SpaceGrotesk-OFL.txt)); other text uses the phone's font.
- Tabs and controls use the app's own line icons: a flash for Send, waves for Receive, a clock for History.
- The launcher icon is a lamp radiating three dots, three dashes and three dots (SOS), amber on near-black.
- Layout: a compact page title, content in outlined cards, and each screen's main action fixed at the bottom
  within thumb reach. See [../ux/UX_REVIEW.md](../ux/UX_REVIEW.md).
- The app runs on Android 14 (API 34) and newer and is installable on devices without flash, camera or microphone.

## Implementation

| Responsibility | Code |
|---|---|
| Composition root: which concrete classes are used | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L45) |
| Tabs and mutual exclusion of sending and receiving | [`Tab`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L52), [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L60), [`select`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L82) |
| Reusing a history entry on the Send tab | [`useMessage`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L89) |
| Opening and closing Settings | [`openSettings`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L94) and the top bar in [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L60) |
| Hiding the contents in the list of recent apps | [`MainActivity.onCreate`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L87) |
| Colours, fonts, theme | [`SignalColors`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Theme.kt#L17), [`SosinTheme`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Theme.kt#L100), window: [`themes.xml`](../../app/src/main/res/values/themes.xml) |
| Icons | [`SosinIcons`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinIcons.kt#L12) |
| Permissions, optional hardware, launcher entry | [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) |
| Supported Android versions, dependencies | [`app/build.gradle.kts`](../../app/build.gradle.kts) |
| Launcher icon | [`ic_launcher_foreground.xml`](../../app/src/main/res/drawable/ic_launcher_foreground.xml) |
| CI build of the APK | [`.github/workflows/build.yml`](../../.github/workflows/build.yml) |

## Tests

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
