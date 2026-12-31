# 13 – Settings: signal speed and tone frequency

## Summary

A Settings screen, opened with the sliders button in the top bar, lets the user set the Morse signal
speed and the tone frequency, and play a test tone. The values are remembered between app launches.

## Behaviour

- **Speed:** 5–20 words per minute in steps of 1, default 10. Used for sending
  ([03](03-transmission-speed.md)) and as the receiver's hint when every mark has the same length
  ([08](08-signal-decoding.md)).
- **Tone frequency:** 400–20 000 Hz in steps of 100, default 800. Used for the beeps that are sent
  ([06](06-send-sound.md)) and as the frequency the microphone starts listening at; the microphone finds a
  sender's tone at any other supported frequency by itself ([16](16-calibration-signal-meter.md)).
  - 20 000 Hz is the technical ceiling: audio is played and recorded at 44 100 samples per second, which cannot
    carry anything above 22 050 Hz, and phone speakers and hearing end at about 20 000 Hz.
  - The slider is logarithmic (every doubling of the frequency takes the same length), so the usual low tones
    are not squeezed into its first few percent. The − and + buttons change the value by exactly one step.
- Values outside a range are clamped; a frequency is rounded to the nearest 100 Hz.
- Changes are saved immediately and survive closing the app.
- A change takes effect from the next transmission or listening session. Opening Settings stops
  the current one ([12](12-app-shell.md)).
- "Reset to defaults" restores 10 wpm and 800 Hz; it is disabled when the defaults are already set.
- "Play test tone" plays the letter V at the current speed and frequency ([16](16-calibration-signal-meter.md)).
- The Send tab shows the current speed and frequency; the Receive tab shows the frequency in microphone mode
  (the detected one while listening).

## Implementation

| Responsibility | Code |
|---|---|
| Setting values, defaults and ranges | [`MorseSettings`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L9) and its [constants](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L20) |
| Clamping and rounding | [`MorseSettings.normalized`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L16) |
| Storage abstraction | [`SettingsRepository`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L59) |
| Persistent storage (app preferences) | [`SharedPreferencesSettingsRepository`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SharedPreferencesSettingsRepository.kt#L9) |
| Screen logic | [`SettingsViewModel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L19): [`onWpmChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L29), [`onToneHzChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L31), [`resetToDefaults`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L33) |
| Screen layout | [`SettingsScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt#L31), [`IntSetting`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt#L97) |
| Test tone ([16](16-calibration-signal-meter.md)) | [`SettingsViewModel.playTestTone`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L36), [`TestTone`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt#L75) |
| Logarithmic slider scale for the tone | [`ToneScale`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L45) |
| Settings button, back navigation | [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L69), [`openSettings`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L105) |
| Handing settings to the consumers | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L48) |
| Speed used when sending | [`SendViewModel.send`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L103) |
| Speed used as the receiver's hint | [`ReceiveViewModel.accept`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L112) |
| Frequency used for beeps | [`ToneTransmitter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/Transmitters.kt#L39) |
| Frequency used for listening | [`MicrophoneLevelSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/MicrophoneLevelSource.kt#L23) |

Consumers receive only what they need: view models get the read-only `StateFlow<MorseSettings>`,
the tone transmitter and microphone source get a function returning the frequency. Only
`SettingsViewModel` can write. It also gets a `MorseTransmitter` for the test tone.

## Tests

- [`ToneScaleTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ToneScaleTest.kt) – slider ends, logarithmic placement, round trip, every position gives a supported frequency.
- [`SettingsViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SettingsViewModelTest.kt) – defaults, stored values shown, speed and frequency
  changes stored, clamping, rounding to 100 Hz, reset, test tone.
- [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt) – `send transmits the schedule at the speed from settings on the selected channels only`.
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – `speed from settings tells dots from dashes when all marks are equally long`.
- [`FakeSettingsRepository`](../../app/src/test/kotlin/io/github/raulkivi/sosin/FakeSettingsRepository.kt) is the in-memory repository used by these tests.
- `SharedPreferencesSettingsRepository` is a thin adapter and is verified on a device.

## Changing this feature


- **Range, step or default:** the constants in `MorseSettings`. Keep the frequency step a multiple of
  100 Hz (the tone detector's bin width).
- **Add a setting:** add a field with a default to `MorseSettings` (and to `normalized` if it has a range),
  a key in `SharedPreferencesSettingsRepository`, a handler in `SettingsViewModel` and a control in
  `SettingsScreen`. Start with a test in `SettingsViewModelTest`.
- **Other storage** (for example DataStore): implement `SettingsRepository` and swap it in `MainActivity`.

## Known limits

- Low frequencies (400–500 Hz) are quiet on small phone speakers.
- High frequencies are untested on a phone: above about 15 000 Hz the speaker is weak and many people cannot hear
  the tone, and the microphone path of some phones filters high tones out. Use the test tone and the signal meter to check.
- Not yet verified on a physical phone.
