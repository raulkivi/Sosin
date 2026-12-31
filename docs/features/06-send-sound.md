# 06 – Send by sound

## Summary

The message is played as 800 Hz beeps through the speaker.

## Behaviour

- Marks are a sine tone of 800 Hz at 44.1 kHz, gaps are silence.
- Each beep fades in and out over 5 ms to avoid clicks.
- The whole message is rendered first and played in one piece, so timing is sample-accurate.
- Playback uses the media volume and stops immediately when the transmission is stopped.

## Implementation

| Responsibility | Code |
|---|---|
| Tone frequency and sample rate (shared with the receiver) | [`MorseAudio`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L9) |
| Schedule → PCM samples | [`ToneSynthesizer.synthesize`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L39) |
| Playback | [`ToneTransmitter.transmit`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/Transmitters.kt#L40) |
| Registration for `Channel.SOUND` | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L46) |

## Tests

- [`AudioTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/AudioTest.kt) – `synthesizer renders tone for marks and silence for gaps`.
- [`MorseReceiverTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseReceiverTest.kt) – `decodes synthesized audio with background noise end to end`.
- Playback itself (`AudioTrack`) is verified on a device.

## Changing this feature

- **Pitch:** `MorseAudio.TONE_HZ`. Sender and receiver both read it, so they stay matched.
  Keep it a multiple of 100 Hz so it falls exactly on a detector bin ([10](10-receive-microphone.md)).
- **Loudness or fade:** constructor parameters of `ToneSynthesizer`.

## Known limits

- Volume follows the phone's media volume; the app does not raise it.
- Not yet verified on a physical phone.
