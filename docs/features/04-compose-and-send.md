# 04 – Composing and sending a message

## Summary

On the Send tab the user types a message, sees it as Morse, chooses one or more output channels and sends it.
A transmission can be stopped at any time.

## Behaviour

- The Morse preview updates on every keystroke; characters without a code are listed as skipped.
- Channels are flashlight, sound and vibration; flashlight and sound are selected by default.
- Send is possible only when there is something to send, at least one channel is selected and nothing is being sent.
- All selected channels play the same schedule at the same time.
- Speed and tone frequency come from Settings ([13](13-settings.md)) and are shown below the channels.
- While sending, the inputs are disabled and the Send button becomes Stop; Stop cancels every channel.
- If a channel fails (for example no flashlight), the transmission ends and the reason is shown.
- Leaving the Send tab or opening Settings stops the transmission ([12](12-app-shell.md)).

## Implementation

| Responsibility | Code |
|---|---|
| Channel list | [`Channel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/MorseTransmitter.kt#L6) |
| Contract every channel fulfils | [`MorseTransmitter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/MorseTransmitter.kt#L9) |
| Screen state and the `canSend` rule | [`SendUiState`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L18) |
| Typing, channel selection | [`SendViewModel.onTextChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L38), [`toggleChannel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L42) |
| Scheduling and parallel transmission, error handling | [`SendViewModel.send`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L46) |
| Cancelling | [`SendViewModel.stop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L65) |
| Screen layout | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L32), [`MorseText`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L94) |
| Which transmitter serves which channel | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L57) |

## Tests

- [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt) – preview and unsupported characters, selected channels only,
  sending flag, stop cancels, nothing sent when empty or no channel, failing transmitter reported.

## Changing this feature

- **New channel:** see the table in [README.md](README.md#adding-a-feature); `SendViewModel` needs no change.
- **Default channels:** `SendUiState.channels`.
- **Repeat / loop a message:** wrap the `coroutineScope { ... }` call in `SendViewModel.send` in a loop driven by a new state field.

## Known limits

- Text input only; there is no on-screen telegraph key.
- No message history.
- Screen texts are English and hard-coded in the composables.
