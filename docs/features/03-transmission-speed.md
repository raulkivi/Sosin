# 03 – Transmission speed and timing

## Summary

Messages are sent with standard Morse timing at a speed the user picks between 5 and 20 words per minute.

## Behaviour

- One unit lasts `1200 / wpm` milliseconds (the PARIS standard: 12 wpm → 100 ms).
- Dot = 1 unit on, dash = 3 units on.
- Gap inside a letter = 1 unit, between letters = 3 units, between words = 7 units.
- Speed is selectable from 5 to 20 wpm, default 10; values outside the range are clamped.
- The receiver does not need to know the speed ([08](08-signal-decoding.md)).

## Implementation

| Responsibility | Code |
|---|---|
| On/off interval | [`Signal`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Signal.kt#L4) |
| Unit lengths, wpm conversion | [`MorseTiming`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Signal.kt#L7), [`MorseTiming.fromWpm`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Signal.kt#L20) |
| Written Morse → on/off schedule | [`SignalScheduler.schedule`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Signal.kt#L26) |
| Default speed and allowed range | [`SendUiState.DEFAULT_WPM`, `WPM_RANGE`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L29) |
| Speed setting | [`SendViewModel.onWpmChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L46) |
| Speed slider | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L32) |

## Tests

- [`SignalSchedulerTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/SignalSchedulerTest.kt) – unit from wpm, dot/dash lengths, letter and word gaps.
- [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt) – `send transmits the schedule on the selected channels only` checks the schedule at 12 wpm.

## Changing this feature

- **Speed range or default:** the constants in `SendUiState`. The receiver's fallback speed uses the same default
  ([`ReceiveViewModel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L32)).
- **Farnsworth timing** (fast characters, long gaps): add separate gap units to `MorseTiming`; `SignalScheduler`
  already reads every length from it.

## Known limits

- The speed is not remembered after the app is closed.
