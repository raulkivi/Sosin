# 03 – Transmission speed and timing

## Summary

Messages are sent with standard Morse timing at the speed chosen in Settings, between 5 and 20 words per minute.

## Behaviour

- One unit lasts `1200 / wpm` milliseconds (the PARIS standard: 12 wpm → 100 ms).
- Dot = 1 unit on, dash = 3 units on.
- Gap inside a letter = 1 unit, between letters = 3 units, between words = 7 units.
- Speed is set in Settings ([13](13-settings.md)) from 5 to 20 wpm, default 10, and is read when a transmission starts.
- The Send tab shows the current speed.
- The receiver does not need to know the speed ([08](08-signal-decoding.md)).

## Implementation

| Responsibility | Code |
|---|---|
| On/off interval | [`Signal`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Signal.kt#L4) |
| Unit lengths, wpm conversion | [`MorseTiming`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Signal.kt#L7), [`MorseTiming.fromWpm`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Signal.kt#L20) |
| Written Morse → on/off schedule | [`SignalScheduler.schedule`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Signal.kt#L26) |
| Default speed and allowed range | [`MorseSettings.DEFAULT_WPM`, `WPM_RANGE`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L23) |
| Reading the speed when sending | [`SendViewModel.send`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L103) |
| Showing the current speed | [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L81) |
| Changing the speed | [13 – Settings](13-settings.md) |

## Tests

- [`SignalSchedulerTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/SignalSchedulerTest.kt) – unit from wpm, dot/dash lengths, letter and word gaps.
- [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt) – `send transmits the schedule at the speed from settings on the selected channels only`.

## Changing this feature

- **Speed range or default:** the constants in `MorseSettings`.
- **Farnsworth timing** (fast characters, long gaps): add separate gap units to `MorseTiming`; `SignalScheduler`
  already reads every length from it.

## Known limits

- A speed change does not affect a transmission that is already running.
