# 16 – Calibration and signal meter

## Summary

While listening, a row of level bars shows how strong the signal has been over the last two seconds and where the on/off threshold lies.
The microphone finds the sender's tone frequency by itself, so the two phones do not need the
same frequency setting. Settings has a "Play test tone" button for checking volume and pitch.

## Behaviour

Signal meter (Receive tab, microphone and camera, only while listening):

- 32 bars show the level sampled every 60 ms, newest on the right; a dashed horizontal line marks the on/off threshold. Both values
  come from the detector that decodes the signal ([08](08-signal-decoding.md)), so the meter shows what the decoder sees.
- The threshold is halfway between the lowest and highest level of the last 10 seconds. While no carrier
  is recognised, the line shows the level a signal has to exceed to be recognised: the larger of
  *contrast ratio × lowest level* and *lowest level + minimum range*. Loud background noise therefore pushes the line up.
- A bar is amber when its level was above the line at that moment and grey when it was below, so dots and dashes
  show up as short and long amber groups.
- Reading it: bars that never reach the line mean the signal is too weak (move closer, raise the volume);
  a high line with the bars hovering just below it means the noise is too high.
- Microphone levels are shown on a decibel scale from −70 dB (empty) to 0 dB = full scale (full),
  because tone amplitudes are small fractions of full scale. Camera brightness is shown linearly, 0–1.
- The meter is refreshed at most every 30 ms (of sample time) and is emptied by Stop, Clear and switching the source.
- Updating the meter redraws the bars only; the rest of the Receive screen is not recomposed.

Automatic tone frequency (microphone only):

- Every 10 ms block the strength of every supported frequency is measured: 400–20 000 Hz in 100 Hz steps
  (the range and step of the setting, [13](13-settings.md)).
- A frequency *stands out* in a block when it is the strongest one, its amplitude is at least 0.003
  of full scale and at least 4× the median of all measured frequencies.
- Listening starts locked on the frequency from Settings. The lock moves to another frequency when that one
  stood out for 4 blocks in a row (40 ms; the shortest dot, at 20 wpm, is 60 ms).
- Levels are passed on 4 blocks (40 ms) late, so the tone that caused a switch is reported at the new
  frequency from its first block: the first dot or dash of a message is not shortened.
- The lock does not move in the middle of a message: every block in which the locked frequency stood out
  protects the lock for 10 further blocks, up to 3 seconds. One dot therefore protects the lock for
  10 units, longer than a word gap (7 units), at any speed. A false lock caused by a short noise is given up equally quickly.
- The Receive tab says in plain words that the tone is found automatically; while listening it names the frequency it is locked on.
- The camera is not affected.

Test tone (Settings):

- "Play test tone" plays the letter V (`...-`) through the speaker at the configured speed and tone
  frequency, using the same transmitter as sending by sound ([06](06-send-sound.md)).
- While it plays the button reads "Stop test tone" and stops it. It cannot be started twice.
- It stops when the Settings screen is left.
- If the speaker cannot be used, the reason is shown under the button; the next attempt clears it.

## Implementation

| Responsibility | Code |
|---|---|
| Latest level and threshold of the detector | [`EdgeDetector.level`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L29), [`EdgeDetector.threshold`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L36), computed in [`accept`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L39) |
| Passing them on with the decoded text | [`Reception`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseReceiver.kt#L7), [`MorseReceiver.snapshot`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseReceiver.kt#L23) |
| Meter scales (linear, decibel) | [`LevelScale`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/LevelScale.kt#L6), [`LinearLevelScale`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/LevelScale.kt#L11), [`DecibelLevelScale`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/LevelScale.kt#L19) |
| Meter state, kept apart from the screen state | [`SignalMeter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L42), [`ReceiveViewModel.meter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L59) |
| Publishing at most every 30 ms, emptying | [`ReceiveViewModel.showOnMeter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L134), [`resetMeter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L144), [`METER_INTERVAL_MS`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L181) |
| Scale per source | [`ReceiveViewModel.meterScale`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L151), [`MICROPHONE_SCALE`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L182) |
| Keeping the recent levels | [`LevelHistory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LevelHistory.kt#L7) |
| Drawing the bars and the threshold line | [`SignalMeterBar`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SignalMeterBar.kt#L38), placed by [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L65) |
| Handing the meter to the screen without recomposing it | [`signalMeter` in `SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L82) |
| Choosing the frequency that carries the signal (lock, hold, delay) | [`ToneFrequencyTracker`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/ToneFrequencyTracker.kt#L18): [`accept`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/ToneFrequencyTracker.kt#L49), [`track`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/ToneFrequencyTracker.kt#L59), [`outstanding`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/ToneFrequencyTracker.kt#L83) |
| Measuring all frequencies of a block | [`ToneAnalyzer.analyze`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/ToneAnalyzer.kt#L28), result [`ToneLevel`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/ToneAnalyzer.kt#L4) |
| Supported frequencies | [`MorseSettings.TONE_FREQUENCIES`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L36) |
| Using the analyzer on microphone audio | [`MicrophoneLevelSource.levels`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/MicrophoneLevelSource.kt#L30) |
| Frequency carried with each sample | [`LevelSample.frequencyHz`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/LevelSource.kt#L9) |
| Frequency in the screen state | [`ReceiveUiState.detectedToneHz`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L35), set in [`ReceiveViewModel.accept`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L112) |
| Frequency text on the Receive tab | [`toneDescription`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt#L194) |
| Test tone logic and state | [`SettingsViewModel.playTestTone`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L36), [`stopTestTone`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L53), [`TestToneUiState`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L16), pattern [`TEST_PATTERN`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/SettingsViewModel.kt#L63) |
| Test tone button, stopping when the screen is left | [`TestTone`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt#L75), [`SettingsScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt#L31) |
| Giving the settings screen a tone transmitter | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L48) |

`SettingsViewModel` depends on the [`MorseTransmitter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/MorseTransmitter.kt#L9) abstraction, not on
[`ToneTransmitter`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/Transmitters.kt#L39); the frequency is read by the transmitter itself when it starts.

## Tests

- [`EdgeDetectorTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/EdgeDetectorTest.kt) – level and threshold with and without a carrier, a level above the
  reported threshold is recognised, reset.
- [`MorseReceiverTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseReceiverTest.kt) – `snapshot carries the current level and threshold of the detector`;
  end to end: `decodes a noisy message sent at another frequency than the configured one` and
  `stays on the message when another tone sounds in a gap`.
- [`ToneFrequencyTrackerTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/ToneFrequencyTrackerTest.kt) – start on the configured frequency, delayed levels, locking without
  losing the start of the tone, short and interrupted bursts, weak tones and broadband noise, no hopping in gaps,
  hold proportional to the signal seen, moving on after the hold time, giving up a false lock.
- [`ToneAnalyzerTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/ToneAnalyzerTest.kt) – measures the configured tone, finds another supported frequency,
  a configured frequency outside the list.
- [`LevelScaleTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/LevelScaleTest.kt) – linear and decibel mapping, limits.
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – meter values for microphone (decibel) and camera (linear), refresh interval,
  emptying, detected frequency shown and cleared, none for the camera.
- [`SettingsViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SettingsViewModelTest.kt) – supported frequencies; the test tone pattern and speed, playing flag,
  no double start, stop, replay, failure reporting – with a fake transmitter.
- [`LevelHistoryTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/LevelHistoryTest.kt) – order, capacity, scale and signal flag of the recent levels.
- `SignalMeterBar`, the Settings button and `MicrophoneLevelSource` are thin and are verified on a device.

## Changing this feature

- **Meter range for the microphone:** `MICROPHONE_SCALE` in `ReceiveViewModel` (the dB value of the empty end).
- **Another scale or source:** implement `LevelScale` and return it from `ReceiveViewModel.meterScale`.
- **Meter refresh rate:** `METER_INTERVAL_MS` in `ReceiveViewModel`.
- **How eagerly the frequency is switched:** the constructor defaults of `ToneFrequencyTracker`
  (`switchBlocks`, `holdBlocks`, `holdFactor`, `minAmplitude`, `dominanceRatio`). They are counted in blocks,
  so revisit them when `BLOCK_MS` of `MicrophoneLevelSource` changes. Start with a test in `ToneFrequencyTrackerTest`.
- **Other frequencies:** the list passed to `MicrophoneLevelSource` (`MorseSettings.TONE_FREQUENCIES` by default).
  Keep them multiples of `1000 / BLOCK_MS` Hz so that a steady tone does not leak into neighbouring frequencies.
- **Fixed frequency (no detection):** pass `candidates = emptyList()` to `MicrophoneLevelSource`; only the configured frequency is then measured.
- **Test pattern:** `TEST_PATTERN` in `SettingsViewModel` (written Morse).
- **Test other channels** (flashlight, vibration): inject another `MorseTransmitter` into `SettingsViewModel`.

## Known limits

- None of this has been tried on a physical phone: the logic is covered by JVM tests with synthesized audio,
  but the constants (minimum amplitude, dominance ratio, −70 dB meter floor) are not tuned to real microphones and rooms.
- Only the supported frequencies (400–20 000 Hz in 100 Hz steps) are detected; a tone from another source more than about ±50 Hz away from all of them is not found.
- A voice or another tonal sound can pull the lock away while no message is being received; a following Morse tone takes it
  back within 40 ms, but a noise that keeps standing out at one frequency can delay that by up to 3 seconds.
- After a message ends, a sender on another frequency is picked up only once the hold (up to 3 seconds) has passed.
- The decoded signal and the meter lag the sound by 40 ms.
- The threshold line shows the middle of the hysteresis band; the actual switching points are 10 % of the range above and below it.
- The meter has no numeric read-out and gives no spoken or written verdict ("too weak"); the user reads the bars.
- The test tone follows the phone's media volume; nothing is played if the volume is zero, and the app does not say so.
