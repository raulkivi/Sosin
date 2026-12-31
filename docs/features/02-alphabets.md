# 02 – Alphabets: International and Estonian

## Summary

The app knows the International Morse alphabet and the Estonian letters Ä Ö Ü Õ Š Ž.

## Behaviour

- International: A–Z, 0–9 and `. , ? ' ! / ( ) & : ; = + - _ " $ @` (ITU-R M.1677).
- Estonian: Ä `.-.-`, Ö `---.`, Ü `..--`, Š `----`, Ž `--..-`.
- Õ has no code of its own and is sent as Ö (`---.`); a received `---.` is always read as Ö.
- When alphabets are combined, the earlier one wins if two define the same character or code.

## Implementation

| Responsibility | Code |
|---|---|
| Alphabet abstraction | [`MorseAlphabet`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseAlphabet.kt#L4) |
| Table-backed alphabet; first entry wins on shared codes | [`TableAlphabet`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseAlphabet.kt#L10) |
| Combining alphabets | [`CompositeAlphabet`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseAlphabet.kt#L19) |
| International table | [`Alphabets.international`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseAlphabet.kt#L26) |
| Estonian table | [`Alphabets.estonian`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseAlphabet.kt#L46) |
| The combination the app uses | [`Alphabets.internationalWithEstonian`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseAlphabet.kt#L52), chosen in [`MainActivity`](../../app/src/main/kotlin/io/github/raulkivi/sosin/MainActivity.kt#L45) |

## Tests

- [`MorseCodecTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseCodecTest.kt) – `encodes Estonian letters`, `decodes Estonian letters preferring the international reading of shared codes`, `international alphabet alone does not know Estonian letters`, `round trips every international character`.

## Changing this feature

- **Add a language:** create another `TableAlphabet` in `Alphabets`, add it to a `CompositeAlphabet`
  and pass that to the `MorseCodec` in `MainActivity`. No existing class changes.
- **Change which letter a shared code decodes to:** reorder the entries of the table (first wins).
- **Let the user choose the alphabet:** keep the choice in a view model and build the codec from it;
  both view models receive the codec through their constructors.

## Known limits

- The alphabet is fixed at build time; there is no setting for it.
