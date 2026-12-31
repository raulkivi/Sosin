# 17 Languages: English and Estonian

## Summary

Every text of the interface comes from string resources and exists in English and Estonian.
The app follows the phone's language and can be given its own language in the system settings.

## Behaviour

- On a phone set to Estonian the interface is Estonian; in every other language it is English.
- The language can be chosen for this app alone: system Settings → Apps → Sosin → Language.
- Texts with numbers or names in them are templates with placeholders (`%1$d`, `%1$s`), so word order can differ
  between languages. The text that depends on a count ("All 3 saved messages will be deleted") is a plural resource.
- Dates in the history follow the phone's language and region.
- Not translated on purpose: the app name, Morse code itself, the SOS button's title and the default quick messages (OK, HELP, TERE),
  and messages that are stored (they stay as they were typed or received).

## Implementation

| Responsibility | Code |
|---|---|
| English texts (also the fallback) | [`values/strings.xml`](../../app/src/main/res/values/strings.xml) |
| Estonian texts | [`values-et/strings.xml`](../../app/src/main/res/values-et/strings.xml) |
| Languages offered in the system settings | [`locales_config.xml`](../../app/src/main/res/xml/locales_config.xml), referenced by `android:localeConfig` in [`AndroidManifest.xml`](../../app/src/main/AndroidManifest.xml) |
| Screens reading texts with `stringResource` | [`SosinApp`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SosinApp.kt), [`SendScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt), [`ReceiveScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/ReceiveScreen.kt), [`HistoryScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/HistoryScreen.kt), [`SettingsScreen`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SettingsScreen.kt), [`SignalMeterBar`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SignalMeterBar.kt) |
| Labels of enum values (tabs, channels, sources, directions) | maps from the value to a string resource id at the top of each screen file, e.g. `channelLabels` in [`SendScreen.kt`](../../app/src/main/kotlin/io/github/raulkivi/sosin/ui/SendScreen.kt) |

Names of the texts start with the screen they belong to: `send_`, `quick_`, `receive_`, `history_`, `settings_`;
shared ones are `action_`, `tab_`, `channel_`, `source_`.

## Tests

- [`TranslationsTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/TranslationsTest.kt) – Estonian has exactly
  the texts English has, with the same placeholders, and none is empty or left in English by accident.
- [`AppScreensTest`](../../app/src/test/kotlin/io/github/raulkivi/sosin/AppScreensTest.kt) – walks through all four
  screens with the phone set to Estonian and saves pictures (`et-*.png`); the other cases run in English.
- Android lint reports a text that is missing from a translation (`MissingTranslation`).

## Changing this feature

- **New or changed text:** add it to `values/strings.xml` **and** `values-et/strings.xml` under the same name and read
  it with `stringResource(R.string.name)`. Never put user-visible text in Kotlin code. `TranslationsTest` fails until
  both files agree.
- **Text needed outside a composable** (a semantics block, a click handler, a coroutine): read it with
  `stringResource` in the composable first and use the value, as `offerUndo` in `SosinApp` does.
- **New language:** copy `values/strings.xml` to `values-<code>/strings.xml`, translate it, add the language to
  `locales_config.xml`, and add the folder to `TranslationsTest`.
- **Text that depends on a count:** use `<plurals>` and `pluralStringResource`.

## Known limits

- The Estonian texts were written without review by a second Estonian speaker and have not been seen on a phone.
- Error details that come from Android (shown after "Could not send:" / "Saatmine ebaõnnestus:") stay in the
  system's wording, usually English.
- Screen-reader descriptions of the − / + buttons are built from the setting's title ("Vähenda: tooni sagedus").
