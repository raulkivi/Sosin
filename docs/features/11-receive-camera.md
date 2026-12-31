# 11 – Receive by camera

## Summary

The phone watches a flashing light with its back camera and decodes it.

## Behaviour

- A live camera picture is shown while listening so the user can aim.
- For every frame the average brightness of the central half of the picture is measured.
- Light counts as present when brightness is at least 1.15× the darkest level and at least 4 % of full scale above it.
- The camera is released when listening stops, the source changes or the tab is left.
- Requires the `CAMERA` permission ([09](09-listening-session.md)).

## Implementation

| Responsibility | Code |
|---|---|
| Frame → brightness level | [`LuminanceAnalyzer.analyze`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LuminanceAnalyzer.kt#L9) |
| Camera binding, preview, release | [`CameraLevelPreview`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/CameraLevelPreview.kt#L23) |
| Accepting camera levels only while listening on the camera | [`ReceiveViewModel.onCameraLevel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L91) |
| Sensitivity for the camera | [`ReceiveViewModel.newReceiver`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L147) |
| Where the preview is shown | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L60) |

Decoding of the levels: [08 – Signal decoding](08-signal-decoding.md).

## Tests

- [`MorseReceiverTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseReceiverTest.kt) – `decodes levels sampled from a transmitted message` (30 samples per second, like a camera).
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – camera routing and ignoring levels when not listening on the camera.
- Camera binding and frame analysis are verified on a device.

## Changing this feature

- **Measured area or metric** (for example brightest spot instead of average): `LuminanceAnalyzer` only.
- **Lock exposure** for steadier levels: configure the `ImageAnalysis`/camera in `CameraLevelPreview` (Camera2 interop).
- **Front camera:** the `CameraSelector` in `CameraLevelPreview`.

## Known limits

- Auto-exposure reacts to the flashes and weakens the contrast; a dim room, a steady hand and 5–10 wpm help.
- Frame rate (about 30 per second) limits the usable speed to roughly 15 wpm.
- Not yet verified on a physical phone.
