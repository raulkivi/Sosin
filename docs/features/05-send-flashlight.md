# 05 – Send by flashlight

## Summary

The message is flashed with the phone's camera LED.

## Behaviour

- The back camera's flash is switched on for marks and off for gaps.
- Timing follows absolute deadlines, so small scheduling delays do not add up over a long message.
- The light is always switched off at the end, also when the transmission is stopped.
- A phone without a flashlight reports "This device has no flashlight".
- No permission is required.

## Implementation

| Responsibility | Code |
|---|---|
| Flash control and timing | [`TorchTransmitter.transmit`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/Transmitters.kt#L18) |
| Registration for `Channel.TORCH` | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L43) |
| Flash declared as optional hardware | [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml#L13) |

## Tests

- No automated test: the class is a thin adapter over `CameraManager`. Its use through the
  `MorseTransmitter` contract is covered by [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt). Verify on a device.

## Changing this feature

- **Brightness:** use `CameraManager.turnOnTorchWithStrengthLevel` instead of `setTorchMode`.
- **Screen flash as an alternative light:** add a new `MorseTransmitter`; do not extend this class.

## Known limits

- The flashlight cannot be used while the camera is receiving; the app stops reception when the Send tab is opened.
- Not yet verified on a physical phone.
