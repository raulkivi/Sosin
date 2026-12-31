# 15 – Message history and quick messages

## Summary

Every message that is sent or received is saved and listed on the History tab; tapping an entry puts
its text back into the Send screen. The Send screen also offers quick messages: one-tap presets such
as SOS that fill the message field, which the user can extend and prune. Both lists are remembered
between app launches.

## Behaviour

History:

- A message is saved as **sent** when its transmission starts (so a transmission that is stopped or
  fails is saved too). Every transmission is an entry, also of the same text.
- A message is saved as **received** when listening stops, when the received text is cleared and when
  the source is switched, if the received text is not empty.
- One listening session gives one entry: stopping twice, or stopping and then clearing, saves nothing
  new. If listening continues after Stop and the text grows, the session's entry is replaced by the
  longer text. Clear and a source switch start a new session.
- An entry holds the direction, the text (trimmed) and the time it was saved. Blank text is never saved.
- Only the latest 100 entries are kept.
- The History tab lists the entries newest first with direction and local date and time.
- Tapping an entry puts its text into the message field and opens the Send tab.
- On a window 840 dp or wider the same list is also shown beside the Send screen ([12](12-app-shell.md)).
- The bin icon deletes one entry; "Clear all" deletes everything after a confirmation.
- After either, a bar at the bottom offers **Undo**, which puts the removed entries back in their place. Only the latest removal can be undone.
- The history survives closing the app. Stored data that cannot be read is skipped, entry by entry.

Quick messages:

- The Send tab shows the quick messages as chips below the message field; a new installation has
  OK, HELP and TERE. SOS is not among them because it has its own button ([04](04-compose-and-send.md)).
- Tapping a chip replaces the message field with its text.
- "Save message as quick message" adds the current message (trimmed) at the end. It is disabled when
  the message is blank, is already a quick message (ignoring case) or there are already 12.
- **Edit** switches the chips to removal: a tap on a chip removes it, **Done** ends it. Presets can be removed too, and an emptied list stays empty.
- The chips and the button are disabled while sending.
- Quick messages survive closing the app.

## Implementation

| Responsibility | Code |
|---|---|
| Entry and direction | [`HistoryEntry`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/MessageHistory.kt#L8), [`Direction`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/MessageHistory.kt#L5) |
| Clock abstraction | [`WallClock`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/MessageHistory.kt#L17) |
| What Send and Receive may do with the history: save | [`MessageRecorder`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/MessageHistory.kt#L22) |
| History storage abstraction | [`HistoryRepository`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/MessageHistory.kt#L32) |
| Quick message storage abstraction | [`QuickMessageRepository`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/MessageHistory.kt#L43) |
| Presets, maximum count, the "can be added" rule | [`QuickMessages`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/MessageHistory.kt#L50), [`canAdd`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/MessageHistory.kt#L56) |
| Stored text format (one item per line, escaped) | [`HistoryCodec`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/HistoryCodec.kt#L8) |
| Ids, timestamps, newest first, limit of 100, replace, delete, clear | [`StoredHistoryRepository`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/StoredRepositories.kt#L15), [`record`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/StoredRepositories.kt#L24) |
| Quick message list with presets until something is stored | [`StoredQuickMessageRepository`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/StoredRepositories.kt#L63) |
| Persistence abstraction and its adapter (app preferences) | [`TextStorage`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/StoredRepositories.kt#L8), [`SharedPreferencesTextStorage`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/SharedPreferencesTextStorage.kt#L7) |
| Saving a sent message | [`SendViewModel.send`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L103) |
| Saving a received message once per session | [`ReceiveViewModel.saveToHistory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L158), [`startNewSession`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L165), called from [`stop`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L85), [`clear`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L98) and [`selectSource`](../../app/src/main/kotlin/io/github/raulkivi/sosin/receive/ReceiveViewModel.kt#L70) |
| History screen logic | [`HistoryViewModel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/HistoryViewModel.kt#L6) |
| Quick message logic | [`QuickMessagesViewModel`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/QuickMessagesViewModel.kt#L6) |
| History list, delete, clear with confirmation, time format | [`HistoryScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/HistoryScreen.kt#L55), [`HistoryRow`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/HistoryScreen.kt#L100) |
| Quick message chips and the save button | [`QuickMessages`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L264) in [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt#L81) |
| History tab, reusing an entry on the Send tab | [`Tab`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L61), [`useMessage`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt#L100) in `SosinApp` |
| Encryption of the stored text (decorator around any `TextStorage`) | [`EncryptedTextStorage`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/EncryptedTextStorage.kt#L18), [`TextCipher`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/EncryptedTextStorage.kt#L4) |
| AES-GCM cipher and its key in the Android Keystore | [`AesGcmTextCipher`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/AesGcmTextCipher.kt#L12), [`KeystoreKey`](../../app/src/main/kotlin/io/github/raulkivi/sosin/history/KeystoreKey.kt#L13) |
| Wiring: storage files, system clock, who gets which interface | [`MainActivity.viewModelFactory`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L48) |

`SendViewModel` and `ReceiveViewModel` receive only a `MessageRecorder`; reading, deleting and
clearing are available to `HistoryViewModel` alone. Everything except `SharedPreferencesTextStorage`
and the composables is plain Kotlin. Both lists live in the preferences file `messages`
(keys `history` and `quick_messages`).

## Tests

- [`HistoryCodecTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/HistoryCodecTest.kt) – round trip, line breaks, tabs and backslashes in a text, empty
  storage, damaged lines skipped, quick message lines.
- [`StoredHistoryRepositoryTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/StoredHistoryRepositoryTest.kt) – time from the clock, newest first, trimming, blank
  text, restart, unique ids, limit (also the default of 100), replace, delete, clear, unreadable storage.
- [`StoredQuickMessageRepositoryTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/StoredQuickMessageRepositoryTest.kt) – presets, add, duplicates, remove, empty
  list stays empty, maximum count, `canAdd`.
- [`HistoryViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/HistoryViewModelTest.kt) (with `QuickMessagesViewModelTest` in the same file) – what the
  screens show and that delete, clear, add and remove reach the repository.
- [`SendViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/SendViewModelTest.kt) – `a message is saved to the history as sent when its transmission starts`,
  `every transmission is saved, also of the same text`, `nothing is saved when nothing can be sent`.
- [`ReceiveViewModelTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/ReceiveViewModelTest.kt) – saved on stop, nothing saved when nothing was received, the same
  session saved only once, a continued session replaces its entry, clear and source switch save and
  start a new session.
- [`FakeHistory.kt`](../../app/src/test/kotlin/io/github/raulkivi/sosin/FakeHistory.kt) holds the test doubles: `FakeTextStorage`, `FakeClock`, `FakeMessageRecorder`.
- [`EncryptedTextStorageTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/EncryptedTextStorageTest.kt) – nothing readable is stored,
  restart, text of an earlier version is encrypted on first read, undecryptable text, failed encryption.
- [`AesGcmTextCipherTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AesGcmTextCipherTest.kt) – round trip, a new nonce every time,
  changed text and a wrong key are refused, an unavailable key does not crash.
- `SharedPreferencesTextStorage`, `KeystoreKey` and the composables are thin and are verified on a device.

## Changing this feature

- **History size:** `StoredHistoryRepository.DEFAULT_MAX_ENTRIES`, or pass `maxEntries` in `MainActivity`.
- **Presets or their maximum number:** `QuickMessages.DEFAULTS` and `MAX_COUNT`. Changed presets
  reach only installations that have never added or removed a quick message.
- **Another field in an entry** (for example the channel or source): add it to `HistoryEntry` and as a
  new field at the *end* of the line in `HistoryCodec`, accepting lines without it so that stored
  histories stay readable. Start with a test in `HistoryCodecTest`.
- **Other storage** (file, database): implement `TextStorage`, or `HistoryRepository` /
  `QuickMessageRepository` directly, and swap it in `MainActivity`; wrap it in `EncryptedTextStorage` there.
- **Other encryption:** implement `TextCipher` and pass it to `EncryptedTextStorage`. To change the stored form,
  use a new `MARK` and keep reading the old one.
- **Save at another moment** (for example only completed transmissions): move the `history.record`
  call in `SendViewModel.send`; for receiving, change the callers of `ReceiveViewModel.saveToHistory`.
- **Search, filter by direction, share:** `HistoryViewModel` and `HistoryScreen`; the repository needs no change.

## Known limits

- History and quick messages are stored encrypted with a key in the Android Keystore
  ([threat model](../security/THREAT_MODEL.md#controls-in-place)). If that key is lost or unusable, the stored
  history reads as empty and the quick messages return to the presets; while encryption does not work, changes are
  not saved, because a readable text is never written.
- History and quick messages are excluded from cloud backup and device-to-device transfer
  ([threat model](../security/THREAT_MODEL.md#controls-in-place)), so they do not move to a new phone.
- A received text is saved only at Stop, Clear or a source switch (leaving the Receive tab and
  opening Settings stop listening, so they save too). If the app is closed or killed while it is
  still listening, that text is lost.
- Sent messages are not de-duplicated: sending the same text five times gives five entries.
- An entry records neither the channels or source used nor the speed.
- The whole list is rewritten on every change; fine for 100 entries, not meant for thousands.
- No search, export or sharing.
- Developed and unit tested on the JVM only. The screens and the preferences adapter have not yet
  been run on a physical phone.
