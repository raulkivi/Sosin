package io.github.raulkivi.sosin.core

/**
 * Converts between text and written Morse.
 * Written Morse separates letters with a space and words with " / ".
 */
class MorseCodec(private val alphabet: MorseAlphabet) {

    /** Encodes [text]; characters the alphabet does not know are skipped (see [unsupported]). */
    fun encode(text: String): String =
        words(text)
            .map { word -> word.mapNotNull(alphabet::codeFor).joinToString(LETTER_SEPARATOR) }
            .filter { it.isNotEmpty() }
            .joinToString(WORD_SEPARATOR)

    /** Characters of [text] that [encode] would skip. */
    fun unsupported(text: String): Set<Char> =
        text.filterNot { it.isWhitespace() || alphabet.codeFor(it) != null }.toSet()

    /** Decodes written Morse; unknown codes become '?'. */
    fun decode(morse: String): String =
        morse.split('/')
            .map { word -> words(word).map { alphabet.charFor(it) ?: UNKNOWN }.joinToString("") }
            .filter { it.isNotEmpty() }
            .joinToString(" ")

    private fun words(text: String): List<String> = text.split(WHITESPACE).filter { it.isNotEmpty() }

    companion object {
        const val LETTER_SEPARATOR = " "
        const val WORD_SEPARATOR = " / "
        const val UNKNOWN = '?'
        private val WHITESPACE = Regex("\\s+")
    }
}
