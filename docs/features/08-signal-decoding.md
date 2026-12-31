# 08 – Signal decoding with automatic speed detection

## Summary

A stream of measured signal strengths (sound or brightness) is turned into dots, dashes and text,
without knowing how fast the sender is.

## Behaviour

Level → on/off:

- The on/off threshold lies halfway between the lowest and highest level of the last 10 seconds, so it adapts to the surroundings.
- A carrier is recognised only if the highest level exceeds the lowest by a minimum ratio and a minimum absolute amount; otherwise everything counts as off.
- Hysteresis (±10 % of the range) prevents flicker around the threshold.
- The latest level and the threshold are reported with the decoded text, for the signal meter ([16](16-calibration-signal-meter.md)).

On/off → Morse:

- Leading and trailing silence is ignored.
- Signals shorter than a quarter of the typical mark are treated as glitches and merged into their neighbour.
- If short and long marks are both present, the unit is the average short mark.
- If all marks are equally long, the expected unit (the speed from Settings in the app) decides whether they are dots or dashes; without one, they are compared with the shortest gap.
- A mark of 2 units or more is a dash; a gap of 2 units or more ends a letter; 5 units or more ends a word.
- The whole message is re-decoded on every sample, so earlier letters can be corrected as more signal arrives.

## Implementation

| Responsibility | Code |
|---|---|
| Adaptive threshold, hysteresis, on/off intervals | [`EdgeDetector`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L11), [`accept`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L39), [`carrierPresent`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L74) |
| Limit on kept signals | [`EdgeDetector.DEFAULT_MAX_SIGNALS`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L81) |
| Glitch removal | [`SignalDecoder.removeGlitches`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/SignalDecoder.kt#L31) |
| Speed (unit) estimation | [`SignalDecoder.estimateUnit`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/SignalDecoder.kt#L48) |
| Classifying marks and gaps | [`SignalDecoder.decode`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/SignalDecoder.kt#L15), thresholds in its [companion](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/SignalDecoder.kt#L66) |
| Pipeline levels → text | [`MorseReceiver`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseReceiver.kt#L16), result type [`Reception`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseReceiver.kt#L7) |
| Expected unit from the speed setting | [`ReceiveViewModel.accept`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L112) |
| Detector sensitivity per sensor | [`ReceiveViewModel.newReceiver`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L170) |

## Tests

- [`EdgeDetectorTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/EdgeDetectorTest.kt) – edges, adaptation to ambient level, noise rejection, hysteresis, reported level and threshold, reset, limit on kept signals.
- [`SignalDecoderTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/SignalDecoderTest.kt) – any speed, jitter, leading/trailing silence, glitches, equal-length marks.
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – `speed from settings tells dots from dashes when all marks are equally long`.
- [`MorseReceiverTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseReceiverTest.kt) – 30 fps camera-like sampling and noisy audio, end to end.

## Changing this feature

- **Tolerance for sloppy timing:** the thresholds in `SignalDecoder`'s companion object.
- **Sensitivity:** `minContrastRatio` and `minAbsoluteRange` passed in `ReceiveViewModel.newReceiver`
  (lower = more sensitive, more false signals).
- **Replace the algorithm:** `MorseReceiver` takes the detector and decoder as constructor arguments.

## Known limits

- A message made only of equal marks (only `E`s or only `T`s) sent at a speed far from the receiver's own speed setting can be misread.
- Only the latest 2000 on/off signals (roughly 250 characters) are kept, so memory and decoding time stay bounded
  ([threat model](../security/THREAT_MODEL.md#controls-in-place)). In a longer session the beginning of the text drops off; use Clear between messages.
