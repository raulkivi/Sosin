# 14 – Reliable light reception

## Summary

When receiving by camera, the app finds the flashing light by itself anywhere in the picture, reads
only that spot and keeps the camera's exposure fixed, so a small or distant flashlight still gives a
clear on/off signal. A circle on the preview shows which light is being read.

## Behaviour

Finding the light (bright-spot tracking):

- Every frame is divided into a grid of 16 × 12 cells. A cell's brightness is that of its brightest 4 × 4 pixel patch, so a light much smaller than a cell keeps its full brightness and single noisy pixels do not count.
- The flashing cells are those whose brightness changed most during the last 3 seconds: every cell whose change is at least half of the largest change. The level is the brightest of them, so the light may lie on a cell border or drift into a neighbouring cell.
- Steady lights (lamps, windows) are ignored however bright they are; the light does not have to be in the middle of the picture.
- Nothing is reported to the decoder until some cell has changed by at least 0.1 of full scale. At that moment the last 3 seconds of the found cells are reported at once, so the decoder also knows the dark level from before the first flash.
- Once found, the same spot keeps being read while the light is silent; a stronger flashing elsewhere moves the spot there.

Exposure lock:

- When listening starts the camera gets 1 second to adapt its exposure to the scene. Then automatic exposure is locked and only after that are frames measured.
- If the camera cannot lock exposure, measuring starts anyway.
- The lock is released when the camera is released.

On screen:

- A circle marks the cell that flashes most. There is no circle before a flashing light has been found.
- The hint says the light may be anywhere in the picture.

Sensitivity:

- The decoder accepts the spot's level as a signal when the bright level is at least 1.2× the dark level and at least 0.08 of full scale above it.

## Implementation

| Responsibility | Code |
|---|---|
| Frame → brightness of each grid cell | [`LuminanceGrid.cellLevels`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/LuminanceGrid.kt#L45) |
| Choosing the flashing cells, level, replay of history, keeping the spot | [`BrightSpotTracker.accept`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/BrightSpotTracker.kt#L37), [`variations`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/BrightSpotTracker.kt#L64), result type [`LevelReading`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/BrightSpotTracker.kt#L4) |
| Which cell is tracked | [`BrightSpotTracker.spotCell`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/BrightSpotTracker.kt#L29) |
| Cell → position in the picture, rotation to upright, position in the cropped preview | [`LuminanceGrid.cellCentre`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/LuminanceGrid.kt#L71), [`PicturePoint.rotatedClockwise`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/LuminanceGrid.kt#L6), [`PicturePoint.inFilledView`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/LuminanceGrid.kt#L18) |
| Handing camera frames to grid and tracker, publishing levels and spot | [`LuminanceAnalyzer.analyze`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LuminanceAnalyzer.kt#L26), [`TrackedSpot`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LuminanceAnalyzer.kt#L11) |
| Locking and releasing automatic exposure (Camera2 interop) | [`ExposureLock`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ExposureLock.kt#L18) |
| Settle → lock → start measuring; release | [`CameraLevelPreview`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/CameraLevelPreview.kt#L40), settle time [`EXPOSURE_SETTLE_MS`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/CameraLevelPreview.kt#L33) |
| Drawing the circle | the `Canvas` in [`CameraLevelPreview`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/CameraLevelPreview.kt#L40) |
| Hint text | [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L65) |
| Sensitivity for the camera | [`ReceiveViewModel.newReceiver`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L170) |

The camera itself (binding, permission, preview) is described in [11 – Receive by camera](11-receive-camera.md);
turning levels into text in [08 – Signal decoding](08-signal-decoding.md).

## Tests

- [`BrightSpotTrackerTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/BrightSpotTrackerTest.kt) – silence while nothing flashes, minimum variation, off-centre light next to a brighter steady lamp, replay of history, keeping the spot through silence, drifting between cells, reset, and `a small off-centre light among a bright steady scene decodes end to end`.
- [`LuminanceGridTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/LuminanceGridTest.kt) – cell numbering, unsigned bytes, small light not averaged away, hot pixel diluted, row and pixel stride, truncated last row, cell centre.
- [`PicturePointTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/PicturePointTest.kt) – rotation by quarter turns and mapping into a cropped view.
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – `camera source decodes a light that is only a little brighter than its background`, `camera source treats brightness changes smaller than the tracker reports as noise`.
- `LuminanceAnalyzer`, `ExposureLock` and `CameraLevelPreview` are thin Android adapters without unit tests; they are to be verified on a device.

## Changing this feature

- **Grid size or patch size:** constructor arguments of `LuminanceGrid` (default in the class; `LuminanceAnalyzer` takes the grid as an argument).
- **How quickly the spot is forgotten or how strong a flash must be:** `windowMs`, `minVariation` and `activeFraction` of `BrightSpotTracker`. Keep the camera detector's `minAbsoluteRange` in `ReceiveViewModel.newReceiver` below `minVariation`, otherwise a light the tracker reports is rejected by the decoder.
- **A different tracking strategy** (for example following a moving light): replace `BrightSpotTracker`; `LuminanceAnalyzer` only needs `accept` and `spotCell`.
- **Settle time before the lock:** `EXPOSURE_SETTLE_MS`. **Locking more** (white balance, focus, a fixed exposure time): add capture request options in `ExposureLock.lock`.
- **Look of the marker:** the `Canvas` in `CameraLevelPreview`.

## Known limits

- Not yet verified on a physical phone. In particular the exposure lock, the frame format assumptions and the position of the circle on the preview have only been checked by reasoning and by unit tests of the geometry.
- The phone has to be held still: something bright moving in the picture (or the picture moving over a lamp) also changes cell brightness and can be taken for the light. Whatever flashes most wins.
- The first second after Listen is not measured (exposure is settling). Start sending after the preview has been visible for a moment.
- Exposure is locked at whatever the scene needed when listening started. If the lighting changes a lot afterwards, stop and listen again.
- If the signal light is already on (steadily) while exposure settles in a dark room, exposure is locked dark; this still works but the circle appears only at the first change.
- Phones whose camera cannot lock exposure fall back to tracking alone.
- Frame rate (about 30 per second) still limits the usable speed to roughly 15 wpm.
