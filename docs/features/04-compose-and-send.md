# 04 – Composing and sending a message

## Summary

On the Send tab the user sends SOS with one tap, or types a message (or picks a quick message or a history entry), sees it as Morse,
chooses one or more output channels and sends it. A transmission can be stopped at any time.

## Behaviour

- The red **SOS** button at the top sends SOS at once, whatever is in the message field, and leaves that field as it is.
  It goes out on the chosen channels (by flashlight and sound when none is chosen) and repeats, with a 2 second pause
  between rounds, until **Stop sending** is pressed or the tab is left. It is saved to the history once.
- The Morse preview updates on every keystroke and is drawn as dots and bars (a screen reader gets the written code);
  characters without a code are listed as skipped.
- Channels are flashlight, sound and vibration, shown as three tiles with an icon; flashlight and sound are selected by default.
  A chosen tile is lit in amber and carries a tick.
- Send is possible only when there is something to send, at least one channel is selected and nothing is being sent.
- All selected channels play the same schedule at the same time.
- Speed and tone frequency come from Settings ([13](13-settings.md)) and are shown below the channels.
- While sending, the inputs and the SOS button are disabled and the Send button becomes Stop; Stop cancels every channel.
- If a channel fails (for example no flashlight), the transmission ends and the reason is shown.
- Leaving the Send tab or opening Settings stops the transmission ([12](12-app-shell.md)).
- Starting a transmission saves the message to the history; quick messages and history entries fill the message field ([15](15-message-history.md)).
- A message is at most 250 characters; longer input is cut and a hint is shown ([threat model](../security/THREAT_MODEL.md#controls-in-place)).

## Implementation

| Responsibility | Code |
|---|---|
| Channel list | [`Channel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/MorseTransmitter.kt#L6) |
| Contract every channel fulfils | [`MorseTransmitter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/MorseTransmitter.kt#L9) |
| Screen state and the `canSend` rule | [`SendUiState`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L27) |
| Typing, channel selection | [`SendViewModel.onTextChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L58), [`toggleChannel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L99) |
| Scheduling and parallel transmission, error handling | [`SendViewModel.send`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L103) |
| Message length limit | [`SendUiState.MAX_MESSAGE_LENGTH`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L42) |
| SOS: immediate, repeating, fallback channels | [`SendViewModel.sendSos`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L113), [`SOS_PAUSE_MS`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L152) |
| Cancelling | [`SendViewModel.stop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L140) |
| Screen layout | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L81), [`SosButton`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L232), [`ChoiceTile`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/Components.kt#L193) |
| Morse drawn as dots and bars | [`morseLetters`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/MorseMarks.kt#L28), [`MorseMarks`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/MorseMarks.kt#L42) |
| Which transmitter serves which channel | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L48) |

## Tests

- SOS (starts at once, repeats with a pause, stops, saved once, fallback channels, ignored during a transmission):
  [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt).
- Splitting Morse into letters and words for drawing: [`MorseMarksTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/MorseMarksTest.kt).
- The SOS button and the Morse description on the screen: [`AppScreensTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AppScreensTest.kt).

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
