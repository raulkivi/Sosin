# 12 – App shell: tabs, theme and wiring

## Summary

The app has two tabs, Send and Receive, a Settings screen behind the gear icon, follows the system's colours and light/dark mode, and
runs on Android 14 or newer.

## Behaviour

- Bottom navigation switches between Send and Receive; the selected tab survives rotation.
- Opening Send stops listening; opening Receive stops a transmission. (Flashlight and camera cannot be used together, and the phone should not decode its own beeps.)
- The gear icon in the top bar opens Settings ([13](13-settings.md)); the back arrow or the system back gesture returns. Opening Settings stops sending and listening.
- Colours come from the system's dynamic colour scheme, in light or dark mode.
- The app runs on Android 14 (API 34) and newer and is installable on devices without flash, camera or microphone.

## Implementation

| Responsibility | Code |
|---|---|
| Composition root: which concrete classes are used | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L57) |
| Tabs and mutual exclusion of sending and receiving | [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L111), [`select`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L124) |
| Opening and closing Settings | [`openSettings`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L130) and the top bar in [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L111) |
| Theme | [`SosinTheme`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L96) |
| Permissions, optional hardware, launcher entry | [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) |
| Supported Android versions, dependencies | [`app/build.gradle.kts`](../../app/build.gradle.kts) |
| Launcher icon | [`ic_launcher_foreground.xml`](../../app/src/main/res/drawable/ic_launcher_foreground.xml) |
| CI build of the APK | [`.github/workflows/build.yml`](../../.github/workflows/build.yml) |

## Tests

- No automated UI tests. The view models behind both tabs are covered by
  [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt) and [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt).

## Changing this feature

- **New tab** (for example History): add a value to the `Tab` enum and a branch in `SosinApp`.
- **Swap an implementation** (other transmitter, other alphabet): only `viewModelFactory` changes.
- **Support older Android versions:** lower `minSdk` and replace the API 31+ calls (`VibratorManager`, dynamic colours).

## Known limits

- English only.
- The selected channels and receive source are not saved between launches (speed and tone frequency are).
