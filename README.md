# Sosin

Send and receive messages in Morse code with a Samsung Galaxy S24 or newer
(any phone running Android 14+ works). No network, account or server is involved:
one phone flashes, beeps or buzzes the message and the other one watches or listens.

*Sosin* is Estonian for "whisper".

## What it does

| | How |
|---|---|
| **SOS** | One tap on the red button sends SOS with the flashlight and sound and repeats it until you stop it. |
| **Send** | Type a message. It is shown as Morse and transmitted with the **flashlight**, **sound** (beeps) and/or **vibration**. |
| **Receive by sound** | The microphone listens for the beep tone and the message appears as it is decoded. |
| **Receive by light** | Point the back camera at the flashing light. The app finds the light anywhere in the picture, marks it with a circle and decodes its flashes. |
| **History** | Sent and received messages are saved (latest 100) on the **History** tab; tap one to send it again, delete single entries or clear all. |
| **Quick messages** | One-tap presets on the Send tab (OK, HELP, TERE); add your own from the current message or remove them. |
| **Signal meter** | While listening, bars show the signal level of the last seconds and a line shows the on/off threshold, so you can see whether the signal is too weak or the noise too high. |
| **Settings** | The sliders button opens Settings: signal **speed** (5–20 words per minute, default 10) and **tone frequency** (400–20 000 Hz, default 800), and a **test tone** to check volume and pitch. They are remembered between launches. |

The receiver works out the sender's speed and tone frequency by itself, so both phones do not need the same settings.

Supported characters: A–Z, 0–9, `. , ? ' ! / ( ) & : ; = + - _ " $ @` and the Estonian
letters Ä Ö Ü Õ Š Ž. Õ has no Morse code of its own and is sent as Ö (`---.`), so it arrives as Ö.

## Using it

1. **Phone A – Receive tab:** pick *Microphone* or *Camera*, tap **Listen** and grant the permission.
2. **Phone B – Send tab:** type the message, choose the channels, tap **Send**.
3. Phone A shows the dots and dashes and the decoded text. **Clear** starts over. **Stop** or **Clear** saves the text to the History tab.

Tips:

- Sound: keep the phones within a metre or two and turn media volume up. *Play test tone* in Settings lets you hear how loud it is.
- Watch the signal meter: the bar should jump past the line on every dot and dash and fall well below it in between.
- Light: tap **Listen** a moment before the other phone starts sending (the camera first fixes its
  exposure), hold the receiving phone still and prefer a slower speed (5–10 wpm). The light can be
  anywhere in the picture; a circle appears on it once its flashing has been noticed.

## Privacy

- **What you send is public.** Light, sound and vibration reach everyone nearby, and anyone who knows Morse code or
  has a decoder can read it, also your position if you add it. Nothing is encrypted on the way. Do not send secrets.
- **What you receive is unverified.** Anyone nearby can send; the app cannot tell who a message is from.
- **Nothing leaves the phone otherwise.** The app has no internet access. History and quick messages are stored
  encrypted, are not included in backups, and are not shown in the list of recent apps. Anyone holding the
  unlocked phone can open the app and read the History tab; entries can be deleted there.
- A started transmission continues with the screen off, until the message ends or you press Stop.

Details are in the [threat model](docs/security/THREAT_MODEL.md).

## Build and install

Requirements: JDK 17+ and the Android SDK (platform 35). Android Studio provides both.

```bash
./gradlew test                 # all unit tests (core + app)
./gradlew :app:assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:installDebug    # install on a phone connected over USB (USB debugging enabled)
```

Every pull request is also built by GitHub Actions, which attaches the debug APK
(`sosin-debug-apk`) to the workflow run. The debug APK is for testing only.

Pushing a version tag such as `v1.2` publishes a GitHub release with the signed release APK; see
[docs/RELEASING.md](docs/RELEASING.md), also for the signing key and for what to do when the build reports
"Dependency verification failed" after a dependency change.

## Project layout

- `core/` – pure Kotlin library with all Morse logic; no Android dependency, fully unit tested.
- `app/` – the Android app (Jetpack Compose), a thin shell around `core`.

Documentation lives in `docs/`:

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) – overall design.
- **Location:** "Add my location" on the Send tab puts your GPS position into the message; a received position opens in a map ([details](docs/features/18-send-location.md)).
- **Languages:** English and Estonian; the app follows the phone's language ([details](docs/features/17-languages.md)).
- [docs/ux/UX_REVIEW.md](docs/ux/UX_REVIEW.md) – UX/UI review: the "Signal" design in light and dark, how the interface meets the principles, and open items.
- [docs/security/THREAT_MODEL.md](docs/security/THREAT_MODEL.md) – threat analysis, open findings, accepted risks and the controls in place.
- [docs/features/](docs/features/README.md) – one file per feature with links to the code and tests that implement it, and how to change or add features.

## Status and known limits

- Unit tests cover the Morse logic, the view models and the message history, including end-to-end tests that
  synthesize noisy audio and decode it again. The hardware classes (flashlight, speaker,
  vibration, microphone, camera) and the preferences storage are thin adapters and have **not yet been tried on a real phone**.
- A message whose marks are all the same length (for example only `E`s or only `T`s) cannot reveal
  the sender's speed; the receiver then assumes its own speed setting.
- Text input only; there is no on-screen telegraph key.
