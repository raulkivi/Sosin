# 09 – Listening session: listen, stop, clear

## Summary

On the Receive tab the user chooses microphone or camera, starts listening and watches the message
appear. Listening can be stopped and the received text cleared.

## Behaviour

- The source is microphone (default) or camera. Switching the source stops listening and removes what was received from the screen.
- Listen asks for the microphone or camera permission the first time; if it is refused, a hint is shown and listening does not start.
- While listening, the decoded text, the Morse and a "Signal / Waiting" indicator update live.
- The screen stays on while listening.
- Stop keeps the received text; Clear empties it. Listening again continues the same text.
- Samples that arrive while not listening are ignored.
- If the microphone cannot be opened, listening ends.
- Leaving the Receive tab stops listening ([12](12-app-shell.md)).
- A non-empty received text is saved to the history at Stop, Clear and a source switch, once per session ([15](15-message-history.md)).

## Implementation

| Responsibility | Code |
|---|---|
| Source list | [`ReceiveSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L20) |
| Screen state | [`ReceiveUiState`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L22) |
| Source switch | [`ReceiveViewModel.selectSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L51) |
| Start, stop, clear | [`start`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L59), [`stop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L70), [`clear`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L77) |
| Saving the received text to the history | [`saveToHistory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L102), [`startNewSession`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L109) |
| Feeding a sample and publishing the result (thread-safe) | [`ReceiveViewModel.accept`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L90) |
| Sensor abstraction | [`LevelSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LevelSource.kt#L9), [`LevelSample`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LevelSource.kt#L6) |
| Screen layout, permission request | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L59) |
| Signal indicator, keep screen on | [`SignalIndicator`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L148), [`KeepScreenOn`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L161) |
| Permissions | `CAMERA`, `RECORD_AUDIO` in [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml#L4) |

## Tests

- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – decoding while listening, stop, camera vs microphone routing,
  ignoring samples when not listening, clear and source switch, saving to the history.

## Changing this feature

- **New source:** see [README.md](README.md#adding-a-feature).
- **Start each session with empty text:** call `clear()` at the top of `ReceiveViewModel.start`.
- **Copy / share the text:** the text is already selectable; add a button in `ReceiveScreen`.

## Known limits

- A received message is stored only at Stop, Clear or a source switch; text received when the app is killed while listening is lost ([15](15-message-history.md)).
- Listening works only while the app is in the foreground.
