package io.github.raulkivi.sosin.core

/** Maps characters to Morse codes (strings of '.' and '-') and back. */
interface MorseAlphabet {
    fun codeFor(char: Char): String?
    fun charFor(code: String): Char?
}

/** Alphabet backed by a fixed table. When two characters share a code, the first one listed wins on decoding. */
class TableAlphabet(entries: List<Pair<Char, String>>) : MorseAlphabet {
    private val codes: Map<Char, String> = entries.toMap()
    private val chars: Map<String, Char> = entries.reversed().associate { (char, code) -> code to char }

    override fun codeFor(char: Char): String? = codes[char.uppercaseChar()]
    override fun charFor(code: String): Char? = chars[code]
}

/** Combines alphabets; earlier ones take precedence. New alphabets can be added without changing existing ones. */
class CompositeAlphabet(private val alphabets: List<MorseAlphabet>) : MorseAlphabet {
    override fun codeFor(char: Char): String? = alphabets.firstNotNullOfOrNull { it.codeFor(char) }
    override fun charFor(code: String): Char? = alphabets.firstNotNullOfOrNull { it.charFor(code) }
}

object Alphabets {
    /** ITU-R M.1677 letters, digits and punctuation. */
    val international: MorseAlphabet = TableAlphabet(
        listOf(
            'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.",
            'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..",
            'M' to "--", 'N' to "-.", 'O' to "---", 'P' to ".--.", 'Q' to "--.-", 'R' to ".-.",
            'S' to "...", 'T' to "-", 'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-",
            'Y' to "-.--", 'Z' to "--..",
            '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
            '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
            '.' to ".-.-.-", ',' to "--..--", '?' to "..--..", '\'' to ".----.", '!' to "-.-.--",
            '/' to "-..-.", '(' to "-.--.", ')' to "-.--.-", '&' to ".-...", ':' to "---...",
            ';' to "-.-.-.", '=' to "-...-", '+' to ".-.-.", '-' to "-....-", '_' to "..--.-",
            '"' to ".-..-.", '$' to "...-..-", '@' to ".--.-.",
        ),
    )

    /**
     * Estonian additions. Õ has no code of its own and is sent as Ö (---.),
     * so a received ---. is always read as Ö.
     */
    val estonian: MorseAlphabet = TableAlphabet(
        listOf(
            'Ä' to ".-.-", 'Ö' to "---.", 'Ü' to "..--", 'Õ' to "---.", 'Š' to "----", 'Ž' to "--..-",
        ),
    )

    val internationalWithEstonian: MorseAlphabet = CompositeAlphabet(listOf(international, estonian))
}
