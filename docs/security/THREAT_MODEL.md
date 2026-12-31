# Threat model

Threat analysis of the Sosin Android app (Morse code over light and sound) as of the merge of
features 01–16. Method: data-flow review of the source, manifest, build files and CI workflow,
with threats enumerated per STRIDE category. Nothing here was tested on a physical device.

**Result:** no findings are open. Six risks (three medium, three low) are accepted by the owner as part of what the
app is. Findings that have been fixed are removed from this document; the defences they led to are listed under
[Controls in place](#controls-in-place), and the full text is in the git history of this file.

## What is protected

| Asset | Where it lives | Why it matters |
|---|---|---|
| Message history (sent and received text) and quick messages | App-private preferences file `messages`, encrypted with a key in the Android Keystore | Private conversation content |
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

 GitHub repository ─► GitHub Actions ─► signed release APK ─► user's phone       [boundary 3: build pipeline]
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

None. Numbers are stable and never reused: T-01 to T-07 and T-12 were fixed and removed; the others are under
[Accepted risks](#accepted-risks).

## Accepted risks

Reviewed by the owner and accepted; no change is planned. Revisit when the use of the app changes.

| ID | STRIDE | Risk | Severity | Why it is accepted | What limits it |
|---|---|---|---|---|---|
| T-08 | Spoofing | Received messages are not authenticated: anyone nearby can send text that looks like it came from someone else | Medium | Morse over open air has no sender identity, and the app must stay compatible with any Morse sender | Treat received text as unverified. Agree on a code word outside the app if it matters. |
| T-09 | Information disclosure | Anyone holding the unlocked phone can open the app and read the History tab | Medium | An app lock would add a step in an emergency tool | The phone's lock screen; the stored file itself is encrypted (see Controls in place); entries can be deleted. |
| T-14 | Information disclosure | A message with the position tells everyone who can see or hear the signal where the sender is, and the position stays in the history of both phones | Medium | Sending the position is the purpose of the feature | The position is read only when the user taps "Add my location" (never in the background), is visible in the message before sending and can be deleted; the permission is asked at that moment; the history is encrypted and excluded from backup. |
| T-10 | Denial of service | Jamming: noise or a second light or tone prevents reception | Low | Physical property of the channel | The signal meter and automatic tone detection help the user notice and avoid interference. |
| T-11 | Information disclosure | Sent messages can be seen or heard, and decoded, by everyone nearby | Low | Purpose of the app | Said in the [README](../../README.md#privacy): do not send secrets. |
| T-13 | Denial of service | A transmission (torch, sound, vibration) continues after the app leaves the screen | Low | A started SOS should keep going with the screen off or the phone in a pocket | A message ends by itself; SOS repeats until Stop or until the Send tab is left, which costs battery if it is started by mistake and forgotten. It has no access to sensors or data. |

## Controls in place

Defences checked in the code. Removing or weakening one reopens a threat.

| Area | Observation |
|---|---|
| Received signal volume | [`EdgeDetector`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L11) keeps at most [`DEFAULT_MAX_SIGNALS`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/EdgeDetector.kt#L81) (2000, about 250 characters) signals, so an endless transmission cannot exhaust memory or CPU. Tested in `EdgeDetectorTest`. |
| Message length | [`SendViewModel.onTextChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L58) cuts every message at [`MAX_MESSAGE_LENGTH`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L42) (250 characters) on every path into the field. Tested in `SendViewModelTest`. At the slowest speed that is still about 10 minutes and roughly 50 MB of audio rendered in memory; stream the audio if the limit is ever raised. |
| Backup | [`data_extraction_rules.xml`](../../app/src/main/res/xml/data_extraction_rules.xml) excludes the `messages` file from cloud backup and device transfer; the encryption key is never in a backup either. No automated test. |
| Stored messages | History and quick messages are stored encrypted: [`EncryptedTextStorage`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/EncryptedTextStorage.kt#L18) with AES-GCM ([`AesGcmTextCipher`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/AesGcmTextCipher.kt#L12)) and a key that stays in the Android Keystore ([`KeystoreKey`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/KeystoreKey.kt#L13)). Text of an earlier version is encrypted on first read; a readable text is never written. Tested in `EncryptedTextStorageTest` and `AesGcmTextCipherTest`; the Keystore itself only on a device. |
| Released APK | The release workflow publishes only a release build signed with the owner's key: not debuggable, code shrunk ([`app/build.gradle.kts`](../../app/build.gradle.kts#L22)). It stops before building when the key is missing ([`check-signing.sh`](../../scripts/check-signing.sh), tested by `test-check-signing.sh`). The key is only in the repository's secrets and with the owner; see [RELEASING.md](../RELEASING.md). |
| Build pipeline | Workflow actions are pinned to commit SHAs, [`build.yml`](../../.github/workflows/build.yml) has read-only permissions, [`release.yml`](../../.github/workflows/release.yml) can write contents only in its one job and runs only on version tags, and the Gradle distribution is checked against `distributionSha256Sum` in [`gradle-wrapper.properties`](../../gradle/wrapper/gradle-wrapper.properties). Dependabot proposes updates of the pins. |
| Dependencies | Every build plugin and library is checked against the SHA-256 in [`gradle/verification-metadata.xml`](../../gradle/verification-metadata.xml); a changed artifact fails the build. The checksums were recorded on first download, not checked against signatures. The Android runtime that Robolectric downloads for the screen tests is outside this check; it is used by tests only and is not part of the APK. |
| Screen contents | [`MainActivity.onCreate`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L90) turns off the app's picture in the list of recent apps, so messages are not shown there. Tested in `MainActivityTest`. Screenshots stay possible on purpose: taking one is the user's own act. |
| Sensors in the background | [`MainActivity.onStop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L85) stops listening when the app leaves the screen; the camera is bound to the screen's lifecycle. The activity hook has no automated test. |
| Stored-data parsing | [`HistoryCodec`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/HistoryCodec.kt#L8) escapes tabs, line breaks and backslashes and skips unreadable lines; history is capped at 100 entries and quick messages at 12. |
| Settings | Values read from storage are clamped to their ranges ([`MorseSettings.normalized`](../../app/src/main/kotlin/io/github/raulkivi/sosin/settings/MorseSettings.kt#L16)), so a corrupted file cannot cause a zero or extreme speed. |
| Decoded text | Shown as plain text in Compose; there is no HTML, link or command interpretation, so a received message cannot inject anything. |
| Sensor buffers | The detection windows of `EdgeDetector`, `BrightSpotTracker` and the tone tracker are bounded by time. |
| Permissions | Requested at the moment of use, one at a time; refusal is handled. |

## Keeping this document current

Review and update this file when a change adds a permission, a new input (anything received or imported),
stored data, a network connection, an exported component, or touches the build pipeline. Give new findings the
next free `T-nn` number; never reuse a number. When a finding is fixed, remove it from the open findings and add
the defence to [Controls in place](#controls-in-place). A risk the owner decides to live with goes under
[Accepted risks](#accepted-risks) with the reason.
