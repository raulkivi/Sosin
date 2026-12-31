# 10 – Receive by microphone

## Summary

The phone listens for the Morse tone at the frequency chosen in Settings (800 Hz by default) and decodes it.

## Behaviour

- Audio is recorded at 44.1 kHz mono and analysed in 10 ms blocks.
- For each block the strength of the configured tone alone is measured, so speech and other noise are largely ignored.
- The tone frequency comes from Settings ([13](13-settings.md)) and is read when listening starts; the Receive tab shows it.
- Timestamps are derived from the number of samples read, so they are exact regardless of thread scheduling.
- A tone counts as present when it is at least 3× the quietest level and at least 1 % of full scale above it.
- Requires the `RECORD_AUDIO` permission ([09](09-listening-session.md)).

## Implementation

| Responsibility | Code |
|---|---|
| Single-frequency detector | [`Goertzel.amplitude`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L17) |
| Sample rate and fallback tone frequency | [`MorseAudio`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L9) |
| Recording and per-block levels | [`MicrophoneLevelSource.levels`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/MicrophoneLevelSource.kt#L26), block length [`BLOCK_MS`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/MicrophoneLevelSource.kt#L55) |
| Tone frequency setting | [`MorseSettings.toneHz`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L10), passed in by [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L69) |
| Collecting levels while listening | [`ReceiveViewModel.start`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L59) |
| Sensitivity for the microphone | [`ReceiveViewModel.newReceiver`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L118) |
| Registration | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L64) |

Decoding of the levels: [08 – Signal decoding](08-signal-decoding.md).

## Tests

- [`AudioTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/AudioTest.kt) – the detector measures the target tone and rejects others.
- [`MorseReceiverTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseReceiverTest.kt) – `decodes synthesized audio with background noise end to end`.
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – with a fake `LevelSource`.
- Recording itself (`AudioRecord`) is verified on a device.

## Changing this feature

- **Pitch range or default:** `MorseSettings` (see [06](06-send-sound.md)).
- **Faster speeds:** shorten `BLOCK_MS`; the detector's bandwidth is `1000 / BLOCK_MS` Hz, so shorter blocks let in more noise.
- **Receive tones of other apps or radios:** measure several frequencies per block and pass the strongest to the receiver.

## Known limits

- Only a tone within about ±50 Hz of the configured frequency is detected, so both phones must use the same setting.
- Not yet verified on a physical phone.
