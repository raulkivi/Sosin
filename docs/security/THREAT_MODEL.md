# Threat model

Threat analysis of the Sosin Android app (Morse code over light and sound) as of the merge of
features 01–16. Method: data-flow review of the source, manifest, build files and CI workflow,
with threats enumerated per STRIDE category. Nothing here was tested on a physical device.

**Result:** no critical or high findings are open. Six medium and four low findings remain and are listed below
with a recommendation. Findings that have been fixed are removed from this document; the defences they led to are
listed under [Controls in place](#controls-in-place), and the full text is in the git history of this file.

## What is protected

| Asset | Where it lives | Why it matters |
|---|---|---|
| Message history (sent and received text) and quick messages | App-private preferences file `messages` | Private conversation content |
| Microphone audio and camera frames | In memory only, while listening | Sensor access is the app's most sensitive permission |
| Availability of the app | — | An SOS tool that freezes or crashes is useless when needed |
| Integrity of received text | Decoded live from the signal | The reader may act on it |
| The distributed APK | GitHub release and GitHub Actions artifact | Users install what the pipeline builds |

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

## Open findings

Numbers are stable: T-01 to T-04 were fixed and removed, so the list starts at T-05.

| ID | STRIDE | Threat | Severity | Status |
|---|---|---|---|---|
| T-05 | Information disclosure / Tampering | Distributed APK is a debuggable debug build, signed with a throwaway key | Medium | Open |
| T-06 | Tampering | CI actions pinned by tag, build workflow token not restricted, Gradle distribution checksum missing | Medium | Open |
| T-07 | Tampering | Dependencies are not verified | Medium | Open |
| T-08 | Spoofing | Received messages are not authenticated | Medium | Open (inherent) |
| T-09 | Information disclosure | History is readable by anyone holding the unlocked phone and stored unencrypted | Medium | Open |
| T-14 | Information disclosure | The phone's position is sent openly and kept in the history | Medium | Open (by design, mitigated) |
| T-10 | Denial of service | Jamming: noise or a second light/tone prevents reception | Low | Open (inherent) |
| T-11 | Information disclosure | Sent messages are observable by everyone nearby | Low | Open (inherent) |
| T-12 | Information disclosure | Messages visible in the recent-apps thumbnail and screenshots | Low | Open |
| T-13 | Denial of service | A transmission (torch, sound, vibration) continues after the app leaves the screen | Low | Open (by design) |

### Why they are open, and what to do

| ID | Why it is not fixed now | Recommendation |
|---|---|---|
| T-05 | Needs a signing key that only the owner can create and keep | Add a release build type with a private signing key (kept in GitHub secrets), `isMinifyEnabled = true`, and publish that instead of the debug APK. A debug build is debuggable: with USB debugging enabled, app data can be read over USB. The debug key is new on every run, so an update cannot be checked against the installed version (see [RELEASING.md](../RELEASING.md)). |
| T-06 | Hardening, no known exploit path today | Pin actions to commit SHAs in both workflows, add `permissions: contents: read` to [`build.yml`](../../.github/workflows/build.yml), add `distributionSha256Sum` to [`gradle-wrapper.properties`](../../gradle/wrapper/gradle-wrapper.properties). The release workflow ([`release.yml`](../../.github/workflows/release.yml)) already runs only on version tags, has no permissions except `contents: write` in its one job, and passes the tag name to the shell through an environment variable. |
| T-07 | Requires generating and maintaining verification metadata | Enable Gradle dependency verification (`gradle/verification-metadata.xml`) and automated dependency updates. |
| T-08 | Morse over open air has no sender identity | Treat received text as unverified. If authenticity is needed, add a shared code word or a keyed checksum appended to messages. |
| T-09 | Protected by the Android sandbox and the lock screen | Optional app lock (biometric prompt) for the History tab, or encrypt the file with a Keystore key. |
| T-10 | Physical property of the channel | The signal meter and automatic tone detection already help the user notice and avoid interference. |
| T-11 | Purpose of the app | Do not send secrets; say so in the user documentation. |
| T-12 | Usability trade-off | Set `FLAG_SECURE` on the window if messages should not appear in screenshots or the app switcher. |
| T-13 | A started SOS should keep going with the screen off | Revisit if unexpected sound or light in the pocket becomes a problem. |
| T-14 | Sending the position is the purpose of the feature | See below. |

### T-14 Location — Medium, open by design

- **Threat:** a message with the position tells everyone who can see or hear the signal where the sender is, and the
  position stays in the history of both phones.
- **Mitigations in place:** the position is read only when the user taps "Add my location" (never in the background,
  no tracking), it is visible in the message before sending and can be deleted, the permission is asked at that
  moment, and the history is excluded from backup and device transfer.
- **Residual:** inherent to sending a position over an open channel. Do not send it where that matters.

## Controls in place

Defences checked in the code. Removing or weakening one reopens a threat.

| Area | Observation |
|---|---|
| Received signal volume | [`EdgeDetector`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L11) keeps at most [`DEFAULT_MAX_SIGNALS`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L81) (2000, about 250 characters) signals, so an endless transmission cannot exhaust memory or CPU. Tested in `EdgeDetectorTest`. |
| Message length | [`SendViewModel.onTextChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L57) cuts every message at [`MAX_MESSAGE_LENGTH`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L41) (250 characters) on every path into the field. Tested in `SendViewModelTest`. At the slowest speed that is still about 10 minutes and roughly 50 MB of audio rendered in memory; stream the audio if the limit is ever raised. |
| Backup | [`data_extraction_rules.xml`](../../app/src/main/res/xml/data_extraction_rules.xml) excludes the `messages` file from cloud backup and device transfer. No automated test. |
| Sensors in the background | [`MainActivity.onStop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L74) stops listening when the app leaves the screen; the camera is bound to the screen's lifecycle. The activity hook has no automated test. |
| Stored-data parsing | [`HistoryCodec`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/HistoryCodec.kt#L8) escapes tabs, line breaks and backslashes and skips unreadable lines; history is capped at 100 entries and quick messages at 12. |
| Settings | Values read from storage are clamped to their ranges ([`MorseSettings.normalized`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L16)), so a corrupted file cannot cause a zero or extreme speed. |
| Decoded text | Shown as plain text in Compose; there is no HTML, link or command interpretation, so a received message cannot inject anything. |
| Sensor buffers | The detection windows of `EdgeDetector`, `BrightSpotTracker` and the tone tracker are bounded by time. |
| Permissions | Requested at the moment of use, one at a time; refusal is handled. |

## Keeping this document current

Review and update this file when a change adds a permission, a new input (anything received or imported),
stored data, a network connection, an exported component, or touches the build pipeline. Give new findings the
next free `T-nn` number; never reuse a number. When a finding is fixed, remove it from the open findings and add
the defence to [Controls in place](#controls-in-place).
