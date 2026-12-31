# Feature documentation

One file per implemented feature. Each file says what the feature does, which code implements it,
which tests cover it and how to change it.

## Features

| # | Feature | Area |
|---|---|---|
| 01 | [Text ⇄ Morse conversion](01-text-morse-conversion.md) | core |
| 02 | [Alphabets: International and Estonian](02-alphabets.md) | core |
| 03 | [Transmission speed and timing](03-transmission-speed.md) | core, send |
| 04 | [Composing and sending a message](04-compose-and-send.md) | send |
| 05 | [Send by flashlight](05-send-flashlight.md) | send |
| 06 | [Send by sound](06-send-sound.md) | send |
| 07 | [Send by vibration](07-send-vibration.md) | send |
| 08 | [Signal decoding with automatic speed detection](08-signal-decoding.md) | core |
| 09 | [Listening session: listen, stop, clear](09-listening-session.md) | receive |
| 10 | [Receive by microphone](10-receive-microphone.md) | receive |
| 11 | [Receive by camera](11-receive-camera.md) | receive |
| 12 | [App shell: tabs, theme and wiring](12-app-shell.md) | app |
| 13 | [Settings: signal speed and tone frequency](13-settings.md) | settings |
| 14 | [Reliable light reception: bright-spot tracking and exposure lock](14-reliable-light-reception.md) | core, receive |
| 15 | [Message history and quick messages](15-message-history.md) | history, send, receive |
| 16 | [Calibration and signal meter](16-calibration-signal-meter.md) | core, receive, settings |
| 17 | [Languages: English and Estonian](17-languages.md) | res, ui |
| 18 | [GPS location: send and open in a map](18-send-location.md) | core, location, send, receive, ui |

The overall design is described in [../ARCHITECTURE.md](../ARCHITECTURE.md); security threats and their
mitigations in [../security/THREAT_MODEL.md](../security/THREAT_MODEL.md).

## Conventions

- **Code references** link to a file and line and always name the symbol (class or function).
  Line numbers drift as code changes; the **symbol name is authoritative**. Update the link when
  you touch the code it points to.
- **One feature, one file**, numbered in the order above. Numbers are identifiers only; a new
  feature takes the next free number.
- Every feature file has the same sections: *Summary*, *Behaviour*, *Implementation*, *Tests*,
  *Changing this feature*, *Known limits*. Start from [_template.md](_template.md).

## Changing a feature

1. Read the feature's file; the *Behaviour* list is the specification.
2. Change or add a test listed under *Tests* so that it fails for the new behaviour.
3. Change the code listed under *Implementation* until `./gradlew test` passes.
4. Update the feature file in the same commit: behaviour, code references, tests, limits.
5. If the change touches permissions, stored data, input handling or the build pipeline, review
   [../security/THREAT_MODEL.md](../security/THREAT_MODEL.md) and update it.

## Adding a feature

1. Copy [_template.md](_template.md) to `NN-short-name.md` and add a row to the table above.
2. Write the *Behaviour* list first, then the tests, then the code.
3. Prefer the existing extension points, which need no change to existing classes:

| To add | Implement | Register in |
|---|---|---|
| An alphabet (e.g. Cyrillic) | [`MorseAlphabet`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseAlphabet.kt#L4) (usually a `TableAlphabet`) | [`Alphabets`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseAlphabet.kt#L24), then the codec created in [`MainActivity`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L45) |
| A way to send (e.g. screen flash, Bluetooth) | [`MorseTransmitter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/MorseTransmitter.kt#L9) | a new [`Channel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/MorseTransmitter.kt#L6) value, the map in [`MainActivity`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L45) and the label in [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L81) |
| A way to receive that is pulled (e.g. light sensor) | [`LevelSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LevelSource.kt#L12) | a new [`ReceiveSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L26) value and its detector settings in [`ReceiveViewModel.newReceiver`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L170) |
| A setting | a field in [`MorseSettings`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L9) | storage in [`SharedPreferencesSettingsRepository`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SharedPreferencesSettingsRepository.kt#L9), a handler in [`SettingsViewModel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L19) and a control in [`SettingsScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt#L31) |
| A place that saves messages (e.g. a file or database) | [`TextStorage`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/StoredRepositories.kt#L8), or [`HistoryRepository`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/MessageHistory.kt#L32) for a different history altogether | the repositories created in [`MainActivity`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L45) |
| A different decoding strategy | a class with the role of [`SignalDecoder`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/SignalDecoder.kt#L9) | the constructor of [`MorseReceiver`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseReceiver.kt#L16) |

Logic that does not need Android belongs in `core/`, where it can be unit tested on the JVM.
