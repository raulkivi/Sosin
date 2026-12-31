# 09 – Listening session: listen, stop, clear

## Summary

On the Receive tab the user chooses microphone or camera, starts listening and watches the message
appear. Listening can be stopped and the received text cleared.

## Behaviour

- The source is microphone (default) or camera. Switching the source stops listening and discards what was received.
- Listen asks for the microphone or camera permission the first time; if it is refused, a hint is shown and listening does not start.
- While listening, the decoded text, the Morse and a "Signal / Waiting" indicator update live, and a signal meter shows
  the level and the on/off threshold ([16](16-calibration-signal-meter.md)).
- The screen stays on while listening.
- Stop keeps the received text; Clear empties it. Listening again continues the same text.
- Samples that arrive while not listening are ignored.
- If the microphone cannot be opened, listening ends.
- Leaving the Receive tab stops listening ([12](12-app-shell.md)).

## Implementation

| Responsibility | Code |
|---|---|
| Source list | [`ReceiveSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L22) |
| Screen state | [`ReceiveUiState`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L24) |
| Source switch | [`ReceiveViewModel.selectSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L58) |
| Start, stop, clear | [`start`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L66), [`stop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L77), [`clear`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L84) |
| Feeding a sample and publishing the result (thread-safe) | [`ReceiveViewModel.accept`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L96) |
| Sensor abstraction | [`LevelSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LevelSource.kt#L12), [`LevelSample`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LevelSource.kt#L9) |
| Screen layout, permission request | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L60) |
| Signal meter | [`SignalMeterBar`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SignalMeterBar.kt#L25), fed by [`ReceiveViewModel.meter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L51) |
| Signal indicator, keep screen on | [`SignalIndicator`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L161), [`KeepScreenOn`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L174) |
| Permissions | `CAMERA`, `RECORD_AUDIO` in [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml#L4) |

## Tests

- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – decoding while listening, stop, camera vs microphone routing,
  ignoring samples when not listening, clear and source switch, signal meter.

## Changing this feature

- **New source:** see [README.md](README.md#adding-a-feature).
- **Start each session with empty text:** call `clear()` at the top of `ReceiveViewModel.start`.
- **Copy / share the text:** the text is already selectable; add a button in `ReceiveScreen`.

## Known limits

- Received messages are not stored.
- Listening works only while the app is in the foreground.
