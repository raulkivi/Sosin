# 10 – Receive by microphone

## Summary

The phone listens for the 800 Hz Morse tone and decodes it.

## Behaviour

- Audio is recorded at 44.1 kHz mono and analysed in 10 ms blocks.
- For each block the strength of the 800 Hz tone alone is measured, so speech and other noise are largely ignored.
- Timestamps are derived from the number of samples read, so they are exact regardless of thread scheduling.
- A tone counts as present when it is at least 3× the quietest level and at least 1 % of full scale above it.
- Requires the `RECORD_AUDIO` permission ([09](09-listening-session.md)).

## Implementation

| Responsibility | Code |
|---|---|
| Single-frequency detector | [`Goertzel.amplitude`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L17) |
| Tone frequency and sample rate (shared with the sender) | [`MorseAudio`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L9) |
| Recording and per-block levels | [`MicrophoneLevelSource.levels`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/MicrophoneLevelSource.kt#L23), block length [`BLOCK_MS`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/MicrophoneLevelSource.kt#L51) |
| Collecting levels while listening | [`ReceiveViewModel.start`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L50) |
| Sensitivity for the microphone | [`ReceiveViewModel.newReceiver`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L92) |
| Registration | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L46) |

Decoding of the levels: [08 – Signal decoding](08-signal-decoding.md).

## Tests

- [`AudioTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/AudioTest.kt) – the detector measures the target tone and rejects others.
- [`MorseReceiverTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseReceiverTest.kt) – `decodes synthesized audio with background noise end to end`.
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – with a fake `LevelSource`.
- Recording itself (`AudioRecord`) is verified on a device.

## Changing this feature

- **Pitch:** `MorseAudio.TONE_HZ` (see [06](06-send-sound.md)).
- **Faster speeds:** shorten `BLOCK_MS`; the detector's bandwidth is `1000 / BLOCK_MS` Hz, so shorter blocks let in more noise.
- **Receive tones of other apps or radios:** measure several frequencies per block and pass the strongest to the receiver.

## Known limits

- Only the app's own 800 Hz tone (±50 Hz) is detected.
- Not yet verified on a physical phone.
