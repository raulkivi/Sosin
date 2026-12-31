# 01 – Text ⇄ Morse conversion

## Summary

Typed text is converted to written Morse (dots and dashes) and written Morse is converted back to text.
Every other feature builds on this.

## Behaviour

- Written Morse uses `.` and `-`, one space between letters and ` / ` between words.
- Encoding ignores upper/lower case, trims the text and collapses repeated whitespace (including line breaks).
- Characters without a Morse code are skipped when encoding and can be listed separately, so the UI can warn about them.
- Decoding produces upper-case text; a code that is not in the alphabet becomes `?`.
- Decoding tolerates extra spaces; empty input gives empty output.

## Implementation

| Responsibility | Code |
|---|---|
| Text → Morse | [`MorseCodec.encode`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseCodec.kt#L10) |
| Characters that would be skipped | [`MorseCodec.unsupported`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseCodec.kt#L17) |
| Morse → text | [`MorseCodec.decode`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseCodec.kt#L21) |
| Separators and the unknown marker | [`LETTER_SEPARATOR`, `WORD_SEPARATOR`, `UNKNOWN`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseCodec.kt#L30) |
| Character table lookup (injected) | [`MorseAlphabet`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/MorseAlphabet.kt#L4) – see [02 – Alphabets](02-alphabets.md) |
| Live preview while typing | [`SendViewModel.onTextChange`](../../app/src/main/kotlin/io/github/raulkivi/sosin/send/SendViewModel.kt#L38) |

## Tests

- [`MorseCodecTest`](../../core/src/test/kotlin/io/github/raulkivi/sosin/core/MorseCodecTest.kt) – encoding, decoding, whitespace handling, unsupported characters, full round trip.

## Changing this feature

- The written format (separators, unknown marker) is defined only by the constants in `MorseCodec`.
  [`SignalScheduler`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/Signal.kt#L25) and [`SignalDecoder`](../../core/src/main/kotlin/io/github/raulkivi/sosin/core/SignalDecoder.kt#L9) read and write the same format, so change them together.
- To support more characters, add an alphabet instead of editing the codec ([02](02-alphabets.md)).

## Known limits

- No prosigns (such as SK or AR) and no abbreviations.
