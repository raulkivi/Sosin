# Architecture

Per-feature documentation with code references: [features/README.md](features/README.md).

## Decisions

| Question | Decision |
|---|---|
| How do messages travel? | Light and sound, phone to phone, offline. Vibration is an extra send-only channel. |
| Input | Normal text, converted to Morse. |
| Stack | Kotlin, Jetpack Compose, min SDK 34 (Android 14 – what the Galaxy S24 shipped with), target SDK 35. |
| Alphabet | International (ITU) plus Estonian letters. |

## Modules

```
core  (pure Kotlin/JVM)                      app  (Android)
─────────────────────────                    ─────────────────────────────────────────
MorseAlphabet ◄─ TableAlphabet               send/    SendViewModel ──► MorseTransmitter
              ◄─ CompositeAlphabet                                       ◄─ TorchTransmitter
MorseCodec        text ⇄ written Morse                                   ◄─ ToneTransmitter
MorseTiming       unit lengths from wpm                                  ◄─ VibrationTransmitter
SignalScheduler   Morse → on/off schedule    receive/ ReceiveViewModel ──► LevelSource
EdgeDetector      levels → on/off signals                                ◄─ MicrophoneLevelSource
SignalDecoder     on/off signals → Morse              LuminanceAnalyzer (camera frames → levels)
MorseReceiver     the three above combined   ui/      SendScreen, ReceiveScreen, SettingsScreen, CameraLevelPreview, SignalMeterBar
Goertzel          tone strength in PCM       settings/ MorseSettings, SettingsRepository, SettingsViewModel
ToneSynthesizer   schedule → PCM             MainActivity  composition root
ToneAnalyzer      PCM → level of the tone that carries the signal
ToneFrequencyTracker  picks that tone among the supported frequencies
LevelScale        level → position on the signal meter
```

`app` depends on `core`; `core` depends on nothing.

## Data flow

**Sending:** text → `MorseCodec.encode` → `SignalScheduler.schedule` → list of `Signal(on, durationMs)`
→ every selected `MorseTransmitter` plays the same schedule in parallel.

**Receiving:** sensor → `LevelSample(timestampMs, level 0..1)` → `EdgeDetector` (adaptive threshold
with hysteresis) → `Signal`s → `SignalDecoder` (estimates the unit length, drops glitches, classifies
dots, dashes and gaps) → `MorseCodec.decode` → text.

- Microphone level: Goertzel amplitude over 10 ms blocks of every supported tone frequency; `ToneFrequencyTracker` picks the one
  that carries the signal, starting with the configured one (800 Hz by default). Timestamps come from the sample count.
- Camera level: average luminance of the centre of each frame.

Both sensors produce the same `LevelSample`, so everything after the sensor is shared.

The detector's latest level and threshold travel with the decoded text (`Reception`) and are shown by the
signal meter, scaled by a `LevelScale` (decibels for the microphone, linear for the camera).

**Settings:** speed and tone frequency live in `MorseSettings`, stored through `SettingsRepository`
(`SharedPreferencesSettingsRepository`). `SettingsViewModel` writes them; the other view models, the tone
transmitter and the microphone source only read them. The test tone in Settings is played through a `MorseTransmitter`.

## SOLID

- **Single responsibility** – each class in the table above does one step of the pipeline.
- **Open/closed** – a new alphabet is a new `MorseAlphabet` added to a `CompositeAlphabet`; a new
  output channel is a new `MorseTransmitter` registered in `MainActivity`; nothing existing changes.
- **Liskov** – all transmitters honour the same contract: play the schedule, return when finished,
  stop and clean up on cancellation. The view model treats them identically.
- **Interface segregation** – `MorseTransmitter` and `LevelSource` are single-method interfaces.
- **Dependency inversion** – view models depend on `MorseCodec`, `MorseTransmitter` and `LevelSource`,
  never on Android hardware classes. `MainActivity` is the only place that wires concrete classes.

## Testing

Developed test-first. Tests run on the JVM without a device (`./gradlew test`).

| Area | Tests |
|---|---|
| `MorseCodecTest` | encoding, decoding, Estonian letters, unsupported characters, round trip |
| `SignalSchedulerTest` | standard 1/3/1/3/7 timing, wpm conversion |
| `SignalDecoderTest` | any speed, jitter, glitches, ambiguous messages |
| `EdgeDetectorTest` | adaptive threshold, noise rejection, hysteresis |
| `AudioTest` | tone detection and synthesis |
| `ToneFrequencyTrackerTest`, `ToneAnalyzerTest` | choosing and keeping the tone frequency that carries the signal |
| `LevelScaleTest` | meter scales |
| `MorseReceiverTest` | 30 fps camera-like sampling; noisy synthesized audio decoded end to end, also at a frequency other than the configured one |
| `SendViewModelTest`, `ReceiveViewModelTest`, `SettingsViewModelTest` | UI state and orchestration with fake transmitters, level sources and settings storage |

Hardware adapters are deliberately thin and are verified manually on a device.
