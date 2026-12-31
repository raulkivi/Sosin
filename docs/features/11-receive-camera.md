# 11 – Receive by camera

## Summary

The phone watches a flashing light with its back camera and decodes it.

## Behaviour

- A live camera picture is shown while listening so the user can aim.
- For every frame the brightness of the flashing light is measured, wherever it is in the picture, with the exposure locked ([14](14-reliable-light-reception.md)).
- Light counts as present when that brightness is at least 1.2× the darkest level and at least 8 % of full scale above it.
- The camera is released when listening stops, the source changes or the tab is left.
- Requires the `CAMERA` permission ([09](09-listening-session.md)).

## Implementation

| Responsibility | Code |
|---|---|
| Frame → brightness level of the tracked light ([14](14-reliable-light-reception.md)) | [`LuminanceAnalyzer.analyze`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LuminanceAnalyzer.kt#L26) |
| Camera binding, preview, release | [`CameraLevelPreview`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/CameraLevelPreview.kt#L40) |
| Accepting camera levels only while listening on the camera | [`ReceiveViewModel.onCameraLevel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L102) |
| Sensitivity for the camera | [`ReceiveViewModel.newReceiver`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L165) |
| Where the preview is shown | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L62) |

Decoding of the levels: [08 – Signal decoding](08-signal-decoding.md).

## Tests

- [`MorseReceiverTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseReceiverTest.kt) – `decodes levels sampled from a transmitted message` (30 samples per second, like a camera).
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – camera routing and ignoring levels when not listening on the camera.
- Grid, tracking and marker geometry: see [14](14-reliable-light-reception.md). Camera binding is to be verified on a device.

## Changing this feature

- **How the light is found and measured, exposure lock:** see [14 – Reliable light reception](14-reliable-light-reception.md).
- **Front camera:** the `CameraSelector` in `CameraLevelPreview`.

## Known limits

- The phone must be held still; a steady hand and 5–10 wpm help. More limits of finding the light: [14](14-reliable-light-reception.md).
- Frame rate (about 30 per second) limits the usable speed to roughly 15 wpm.
- Not yet verified on a physical phone.
