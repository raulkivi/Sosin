# 09 – Listening session: listen, stop, clear

## Summary

On the Receive tab the user chooses microphone or camera, starts listening and watches the message
appear. Listening can be stopped and the received text cleared.

## Behaviour

- The source is microphone (default) or camera. Switching the source stops listening and removes what was received from the screen.
- Listen asks for the microphone or camera permission the first time; if it is refused, a hint is shown and listening does not start.
- While listening, the decoded text, the Morse and a "Signal / Waiting" indicator update live, and a signal meter shows
  the level and the on/off threshold ([16](16-calibration-signal-meter.md)).
- The screen stays on while listening.
- Stop keeps the received text; Clear empties it. Listening again continues the same text.
- Samples that arrive while not listening are ignored.
- If the microphone cannot be opened, listening ends.
- Leaving the Receive tab stops listening ([12](12-app-shell.md)).
- A non-empty received text is saved to the history at Stop, Clear and a source switch, once per session ([15](15-message-history.md)).
- Listening stops when the app leaves the screen (Home, app switch, screen off), so the microphone and camera
  are never used in the background ([threat model](../security/THREAT_MODEL.md#controls-in-place)). Rotating the phone does not stop it.

## Implementation

| Responsibility | Code |
|---|---|
| Source list | [`ReceiveSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L26) |
| Screen state | [`ReceiveUiState`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L28) |
| Source switch | [`ReceiveViewModel.selectSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L70) |
| Start, stop, clear | [`start`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L79), [`stop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L85), [`clear`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L98) |
| Saving the received text to the history | [`saveToHistory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L158), [`startNewSession`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L165) |
| Feeding a sample and publishing the result (thread-safe) | [`ReceiveViewModel.accept`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L112) |
| Sensor abstraction | [`LevelSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LevelSource.kt#L12), [`LevelSample`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LevelSource.kt#L9) |
| Screen layout, permission request | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L59) |
| Signal meter | [`SignalMeterBar`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SignalMeterBar.kt#L27), fed by [`ReceiveViewModel.meter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L59) |
| Signal indicator, keep screen on | [`SignalIndicator`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L186), [`KeepScreenOn`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L199) |
| Stopping when the app leaves the screen | [`MainActivity.onStop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L80) |
| Permissions | `CAMERA`, `RECORD_AUDIO` in [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml#L4) |

## Tests

- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – decoding while listening, stop, camera vs microphone routing,
  ignoring samples when not listening, clear and source switch, signal meter, saving to the history.

## Changing this feature

- **New source:** see [README.md](README.md#adding-a-feature).
- **Start each session with empty text:** call `clear()` at the top of `ReceiveViewModel.start`.
- **Copy / share the text:** the text is already selectable; add a button in `ReceiveScreen`.

## Known limits

- A received message is stored only at Stop, Clear or a source switch; text received when the app is killed while listening is lost ([15](15-message-history.md)).
- Listening works only while the app is in the foreground.
