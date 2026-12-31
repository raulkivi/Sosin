# Threat model

Threat analysis of the Sosin Android app (Morse code over light and sound) as of the merge of
features 01–16. Method: data-flow review of the source, manifest, build files and CI workflow,
with threats enumerated per STRIDE category. Nothing here was tested on a physical device.

**Result:** no critical findings; four high findings, all fixed in the change that added this
document; six medium and four low findings remain open and are listed with a recommendation.

## What is protected

| Asset | Where it lives | Why it matters |
|---|---|---|
| Message history (sent and received text) and quick messages | App-private preferences file `messages` | Private conversation content |
| Microphone audio and camera frames | In memory only, while listening | Sensor access is the app's most sensitive permission |
| Availability of the app | — | An SOS tool that freezes or crashes is useless when needed |
| Integrity of received text | Decoded live from the signal | The reader may act on it |
| The distributed APK | GitHub Actions artifact | Users install what the pipeline builds |

## System and trust boundaries

```
 anyone nearby ──light / sound──►  camera / microphone ─► decoder ─► screen ─► history file
 (untrusted)                       [boundary 1: the air]                        [boundary 2: device storage,
                                                                                 backup, USB debugging]
 user ──typing──► Send screen ─► torch / speaker / vibration ──► anyone nearby (broadcast, not secret)

 GitHub repository ─► GitHub Actions ─► debug APK ─► user's phone        [boundary 3: build pipeline]
```

Facts that shape the analysis (checked in the code):

- The app requests only `CAMERA`, `RECORD_AUDIO`, `VIBRATE` and the two location permissions
  ([`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml#L4)). It has **no `INTERNET` permission**, so
  no data can leave the device over the network.
- The only exported component is the launcher activity
  ([`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml#L27)); it accepts no intent data. The app sends two intents: one opens its own page in the system settings, the other opens a map app at a
  received position; that address is built from two range-checked numbers, never from received text. There are no
  services, receivers, providers, deep links, WebViews, native code of its own or logging calls.
- Audio and camera frames are reduced to one brightness/loudness number per block and discarded; they are never
  written to storage.
- Everything received over the air is **untrusted input** from whoever is within earshot or line of sight.

## Attackers considered

| Attacker | Capability |
|---|---|
| Nearby person | Can emit sound and light the phone receives; can see and hear what the phone sends |
| Person with the unlocked phone or its backups | Can open the app, read backups, connect USB |
| Other app on the phone | Standard Android sandbox, no root |
| Supply-chain attacker | Can tamper with a dependency, a GitHub Action or the build output |

Out of scope: a rooted or compromised device, and physical attacks on hardware.

## Severity scale

| Level | Meaning |
|---|---|
| Critical | Remote compromise of the device or silent disclosure of private data to a remote party |
| High | Private data leaves the user's control, sensors are used when the user does not expect it, or an attacker without access to the phone can make the app unusable |
| Medium | Needs physical access or an unusual precondition, or weakens a defence without direct harm |
| Low | Inherent to the medium, cosmetic, or defence in depth |

## Findings

| ID | STRIDE | Threat | Severity | Status |
|---|---|---|---|---|
| T-01 | Denial of service | Endless or long transmission exhausts memory and CPU of the receiver | High | **Fixed** |
| T-02 | Denial of service | Very long message crashes the app when sent | High | **Fixed** |
| T-03 | Information disclosure | Message history leaves the device through backup and device transfer | High | **Fixed** |
| T-04 | Information disclosure | Microphone keeps listening after the app leaves the screen | High | **Fixed** |
| T-05 | Information disclosure / Tampering | Distributed APK is a debuggable debug build | Medium | Open |
| T-06 | Tampering | CI actions pinned by tag, workflow token not restricted, Gradle distribution checksum missing | Medium | Open |
| T-07 | Tampering | Dependencies are not verified | Medium | Open |
| T-08 | Spoofing | Received messages are not authenticated | Medium | Open (inherent) |
| T-09 | Information disclosure | History is readable by anyone holding the unlocked phone and stored unencrypted | Medium | Open |
| T-10 | Denial of service | Jamming: noise or a second light/tone prevents reception | Low | Open (inherent) |
| T-11 | Information disclosure | Sent messages are observable by everyone nearby | Low | Open (inherent) |
| T-12 | Information disclosure | Messages visible in the recent-apps thumbnail and screenshots | Low | Open |
| T-13 | Denial of service | A transmission (torch, sound, vibration) continues after the app leaves the screen | Low | Open (by design) |
| T-14 | Information disclosure | The phone's position is sent openly and kept in the history | Medium | Open (by design, mitigated) |

### T-01 Receiver resource exhaustion — High, fixed

- **Threat:** every on/off signal of a listening session was kept forever, and the whole list was decoded again
  for every sample (100 per second from the microphone). Anyone nearby could beep or flash continuously and make
  the receiving phone slow down, freeze and finally run out of memory. No access to the phone is needed.
- **Fix:** [`EdgeDetector`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L11) keeps at most
  [`DEFAULT_MAX_SIGNALS`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L81) (2000, about 250 characters) completed signals and drops the
  oldest. Memory and per-sample work are now bounded regardless of what is received.
- **Test:** `EdgeDetectorTest` – `keeps only the most recent signals so an endless transmission cannot exhaust memory`.
- **Residual:** in a session longer than about 250 characters the beginning of the text drops off.

### T-02 Oversized message — High, fixed

- **Threat:** the message field had no length limit. The whole message is rendered to audio samples in memory
  before playback (about 88 kB per second of signal), and it is re-encoded on every keystroke, so a pasted long
  text made the app unresponsive and crashed it with an out-of-memory error on Send. Text can also arrive in the
  field from a history entry, so the crash could be prepared by a received message.
- **Fix:** [`SendViewModel.onTextChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L57) cuts the text at
  [`SendUiState.MAX_MESSAGE_LENGTH`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L41) (250 characters, matching what a receiver keeps); the Send screen shows the limit.
  Every path into the field (typing, quick message, history) goes through this function.
- **Test:** `SendViewModelTest` – `a message longer than the limit is cut so it cannot exhaust memory when sent`.
- **Residual:** 250 characters at the slowest speed (5 wpm) is about 10 minutes and roughly 50 MB of audio, and half
  that at the default speed. Stream the audio instead of rendering it whole if longer messages are ever needed.

### T-03 History in backups — High, fixed

- **Threat:** `android:allowBackup="true"` without rules put the message history into Google cloud backup and
  into device-to-device transfer, where it is outside the user's control and outside this app's protection.
- **Fix:** [`data_extraction_rules.xml`](../../app/src/main/res/xml/data_extraction_rules.xml) excludes the
  `messages` preferences file from both cloud backup and device transfer; it is referenced from
  [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml#L19). Settings (speed, tone) are not sensitive and
  are still backed up.
- **Test:** none automated (manifest configuration); Android lint no longer reports `DataExtractionRules`.
- **Residual:** history does not move to a new phone.

### T-04 Listening in the background — High, fixed

- **Threat:** listening was tied to the view model, not to the screen. After pressing Home or switching apps the
  microphone recording kept running until the system intervened, which the user does not expect from a tool that
  shows what it hears.
- **Fix:** [`MainActivity.onStop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L74) stops listening whenever the app leaves the screen
  (not on rotation). The camera was already bound to the screen's lifecycle. Stopping also saves the received
  text to the history.
- **Test:** none automated for the activity hook; `ReceiveViewModel.stop` itself is covered by `ReceiveViewModelTest`.

### Open findings and recommendations

| ID | Why it is not fixed now | Recommendation |
|---|---|---|
| T-05 | Needs a signing key that only the owner can create and keep | Add a release build type with a private signing key (kept in GitHub secrets), `isMinifyEnabled = true`, and publish that instead of the debug APK. A debug build is debuggable: with USB debugging enabled, app data can be read over USB. |
| T-06 | Hardening, no known exploit path today | Pin actions to commit SHAs, add `permissions: contents: read` to [`build.yml`](../../.github/workflows/build.yml), add `distributionSha256Sum` to `gradle-wrapper.properties`. The release workflow ([`release.yml`](../../.github/workflows/release.yml)) runs only on version tags, has no permissions except `contents: write` in its one job, and passes the tag name to the shell through an environment variable; its actions are also pinned by tag. |
| T-07 | Requires generating and maintaining verification metadata | Enable Gradle dependency verification (`gradle/verification-metadata.xml`) and automated dependency updates. |
| T-08 | Morse over open air has no sender identity | Treat received text as unverified. If authenticity is needed, add a shared code word or a keyed checksum appended to messages. |
| T-09 | Protected by the Android sandbox and the lock screen | Optional app lock (biometric prompt) for the History tab, or encrypt the file with a Keystore key. |
| T-10 | Physical property of the channel | The signal meter and automatic tone detection already help the user notice and avoid interference. |
| T-11 | Purpose of the app | Do not send secrets; say so in the user documentation. |
| T-12 | Usability trade-off | Set `FLAG_SECURE` on the window if messages should not appear in screenshots or the app switcher. |
| T-13 | A started SOS should keep going with the screen off | Revisit if unexpected sound or light in the pocket becomes a problem. |

### T-14 Location — Medium, open by design

- **Threat:** a message with the position tells everyone who can see or hear the signal where the sender is, and the
  position stays in the history of both phones.
- **Mitigations in place:** the position is read only when the user taps "Add my location" (never in the background,
  no tracking), it is visible in the message before sending and can be deleted, the permission is asked at that
  moment, and the history is excluded from backup and device transfer (T-03).
- **Residual:** inherent to sending a position over an open channel. Do not send it where that matters.

## Checked and found adequate

| Area | Observation |
|---|---|
| Stored-data parsing | [`HistoryCodec`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/HistoryCodec.kt#L8) escapes tabs, line breaks and backslashes and skips unreadable lines; history is capped at 100 entries and quick messages at 12. |
| Settings | Values read from storage are clamped to their ranges ([`MorseSettings.normalized`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L16)), so a corrupted file cannot cause a zero or extreme speed. |
| Decoded text | Shown as plain text in Compose; there is no HTML, link or command interpretation, so a received message cannot inject anything. |
| Sensor buffers | The detection windows of `EdgeDetector`, `BrightSpotTracker` and the tone tracker are bounded by time. |
| Permissions | Requested at the moment of use, one at a time; refusal is handled. |

## Keeping this document current

Review and update this file when a change adds a permission, a new input (anything received or imported),
stored data, a network connection, an exported component, or touches the build pipeline. Give new findings the
next free `T-nn` number and keep fixed findings in the table with their status.
