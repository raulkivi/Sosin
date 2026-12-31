# 07 – Send by vibration

## Summary

The message is buzzed with the vibration motor, so it can be felt by hand.

## Behaviour

- The motor runs at full strength for marks and is off for gaps.
- The whole schedule is handed to the system as one waveform.
- Vibration is cancelled when the transmission is stopped.
- Vibration is off by default and has no matching receive mode.

## Implementation

| Responsibility | Code |
|---|---|
| Waveform creation and cancelling | [`VibrationTransmitter.transmit`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/Transmitters.kt#L72) |
| Registration for `Channel.VIBRATION` | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L46) |
| Permission | `VIBRATE` in [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml#L6) |

## Tests

- No automated test (thin adapter over `Vibrator`). Channel selection is covered by
  [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt). Verify on a device.

## Changing this feature

- **Strength:** the amplitude value (255) in `VibrationTransmitter`.
- **Receiving vibration** (accelerometer): add a `LevelSource`; see [README.md](README.md#adding-a-feature).

## Known limits

- The motor needs time to spin up and down, so fast speeds blur; 5–10 wpm is realistic.
- Not yet verified on a physical phone.
