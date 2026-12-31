# 06 – Send by sound

## Summary

The message is played as beeps through the speaker, at the tone frequency chosen in Settings (800 Hz by default).

## Behaviour

- Marks are a sine tone at 44.1 kHz, gaps are silence.
- The pitch is the tone frequency from Settings ([13](13-settings.md)), read when a transmission starts.
- Each beep fades in and out over 5 ms to avoid clicks.
- The whole message is rendered first and played in one piece, so timing is sample-accurate.
- Playback uses the media volume and stops immediately when the transmission is stopped.

## Implementation

| Responsibility | Code |
|---|---|
| Sample rate and fallback tone frequency | [`MorseAudio`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L9) |
| Schedule → PCM samples | [`ToneSynthesizer.synthesize`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Audio.kt#L39) |
| Tone frequency setting, default and range | [`MorseSettings.toneHz`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L13) |
| Passing the setting to the transmitter | [`toneHz` in `MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L43) |
| Playback | [`ToneTransmitter.transmit`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/Transmitters.kt#L40) |
| Registration for `Channel.SOUND` | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L38) |

## Tests

- [`AudioTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/AudioTest.kt) – `synthesizer renders tone for marks and silence for gaps`.
- [`MorseReceiverTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseReceiverTest.kt) – `decodes synthesized audio with background noise end to end`.
- Playback itself (`AudioTrack`) is verified on a device.

## Changing this feature

- **Pitch range or default:** the constants in `MorseSettings`. Keep values a multiple of 100 Hz so they fall
  exactly on a detector bin ([10](10-receive-microphone.md)).
- **Loudness or fade:** constructor parameters of `ToneSynthesizer`.

## Known limits

- Volume follows the phone's media volume; the app does not raise it.
- Not yet verified on a physical phone.
