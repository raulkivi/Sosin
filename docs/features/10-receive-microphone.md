# 10 – Receive by microphone

## Summary

The phone listens for the Morse tone, finds its frequency by itself (starting at the one chosen in Settings, 800 Hz by default) and decodes it.

## Behaviour

- Audio is recorded at 44.1 kHz mono and analysed in 10 ms blocks.
- For each block the strength of every supported tone frequency (400–20 000 Hz in 100 Hz steps) is measured, each on its own, so speech and other noise are largely ignored.
- The level of one of them is decoded: the frequency from Settings ([13](13-settings.md), read when listening starts) until another one carries a tone. How the frequency is chosen and kept: [16](16-calibration-signal-meter.md).
- The Receive tab shows the frequency in use.
- Levels are passed on 40 ms late (needed for switching frequency without losing the start of a tone).
- Timestamps are derived from the number of samples read, so they are exact regardless of thread scheduling.
- A tone counts as present when it is at least 3× the quietest level and at least 1 % of full scale above it.
- Requires the `RECORD_AUDIO` permission ([09](09-listening-session.md)).

## Implementation

| Responsibility | Code |
|---|---|
| Measuring all frequencies and following the one with the signal | [`ToneAnalyzer`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/ToneAnalyzer.kt#L11), [`ToneFrequencyTracker`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/ToneFrequencyTracker.kt#L18) |
| Single-frequency detector | [`Goertzel.amplitude`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L17) |
| Sample rate and fallback tone frequency | [`MorseAudio`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L9) |
| Recording and per-block levels | [`MicrophoneLevelSource.levels`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/MicrophoneLevelSource.kt#L30), block length [`BLOCK_MS`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/MicrophoneLevelSource.kt#L61) |
| Tone frequency setting | [`MorseSettings.toneHz`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L13), passed in by [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L40) |
| Collecting levels while listening | [`ReceiveViewModel.start`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L79) |
| Sensitivity for the microphone | [`ReceiveViewModel.newReceiver`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L170) |
| Registration | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L40) |

Decoding of the levels: [08 – Signal decoding](08-signal-decoding.md).

## Tests

- [`AudioTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/AudioTest.kt) – the detector measures the target tone and rejects others.
- [`MorseReceiverTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseReceiverTest.kt) – `decodes synthesized audio with background noise end to end`,
  `decodes a noisy message sent at another frequency than the configured one`.
- [`ToneAnalyzerTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/ToneAnalyzerTest.kt), [`ToneFrequencyTrackerTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/ToneFrequencyTrackerTest.kt) – see [16](16-calibration-signal-meter.md).
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – with a fake `LevelSource`.
- Recording itself (`AudioRecord`) is verified on a device.

## Changing this feature

- **Pitch range or default:** `MorseSettings` (see [06](06-send-sound.md)).
- **Faster speeds:** shorten `BLOCK_MS`; the detector's bandwidth is `1000 / BLOCK_MS` Hz, so shorter blocks let in more noise.
- **Receive tones of other apps or radios:** pass more frequencies to `MicrophoneLevelSource` (`candidates`); see [16](16-calibration-signal-meter.md).

## Known limits

- Only a tone within about ±50 Hz of one of the supported frequencies (400–20 000 Hz in 100 Hz steps) is detected.
- Not yet verified on a physical phone.
