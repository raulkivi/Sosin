# 04 – Composing and sending a message

## Summary

On the Send tab the user types a message (or picks a quick message or a history entry), sees it as Morse, chooses one or more output channels and sends it.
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
- Starting a transmission saves the message to the history; quick messages and history entries fill the message field ([15](15-message-history.md)).
- A message is at most 250 characters; longer input is cut and a hint is shown ([threat model](../security/THREAT_MODEL.md#controls-in-place)).

## Implementation

| Responsibility | Code |
|---|---|
| Channel list | [`Channel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/MorseTransmitter.kt#L6) |
| Contract every channel fulfils | [`MorseTransmitter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/MorseTransmitter.kt#L9) |
| Screen state and the `canSend` rule | [`SendUiState`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L26) |
| Typing, channel selection | [`SendViewModel.onTextChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L57), [`toggleChannel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L98) |
| Scheduling and parallel transmission, error handling | [`SendViewModel.send`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L102) |
| Message length limit | [`SendUiState.MAX_MESSAGE_LENGTH`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L41) |
| Cancelling | [`SendViewModel.stop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L122) |
| Screen layout | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L67), [`MorseText`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L261) |
| Which transmitter serves which channel | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L40) |

## Tests

- [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt) – preview and unsupported characters, selected channels only,
  sending flag, stop cancels, nothing sent when empty or no channel, failing transmitter reported,
  sent messages saved to the history.

## Changing this feature

- **New channel:** see the table in [README.md](README.md#adding-a-feature); `SendViewModel` needs no change.
- **Default channels:** `SendUiState.channels`.
- **Repeat / loop a message:** wrap the `coroutineScope { ... }` call in `SendViewModel.send` in a loop driven by a new state field.

## Known limits

- Text input only; there is no on-screen telegraph key.
- A message is saved to the history when its transmission starts, whether or not it completes ([15](15-message-history.md)).
- Messages from the system when sending fails (after "Could not send:") are not translated.
