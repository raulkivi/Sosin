package io.github.raulkivi.sosin.history

/**
 * The stored text format of the history and the quick messages: one item per line.
 * A history line is `id TAB direction TAB timestampMs TAB text`; a quick message line is the text.
 * Backslash, line breaks and tabs inside a text are escaped, so a text never spans lines.
 */
object HistoryCodec {
    fun encodeEntries(entries: List<HistoryEntry>): String = entries.joinToString("\n") {
        listOf(it.id, it.direction.name, it.timestampMs, escape(it.text)).joinToString("\t")
    }

    /** Lines that cannot be read are skipped. */
    fun decodeEntries(stored: String): List<HistoryEntry> = stored.lineSequence().mapNotNull(::decodeEntry).toList()

    fun encodeMessages(messages: List<String>): String = messages.joinToString("\n", transform = ::escape)

    fun decodeMessages(stored: String): List<String> =
        stored.lineSequence().map(::unescape).filter { it.isNotEmpty() }.toList()

    private fun decodeEntry(line: String): HistoryEntry? {
        val fields = line.split('\t', limit = 4)
        if (fields.size != 4) return null
        val id = fields[0].toLongOrNull() ?: return null
        val direction = Direction.entries.find { it.name == fields[1] } ?: return null
        val timestampMs = fields[2].toLongOrNull() ?: return null
        val text = unescape(fields[3])
        return if (text.isEmpty()) null else HistoryEntry(id, direction, text, timestampMs)
    }

    private fun escape(text: String): String = buildString {
        text.forEach {
            when (it) {
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(it)
            }
        }
    }

    private fun unescape(text: String): String = buildString {
        var i = 0
        while (i < text.length) {
            val c = text[i++]
            if (c != '\\' || i == text.length) {
                append(c)
                continue
            }
            when (val escaped = text[i++]) {
                'n' -> append('\n')
                'r' -> append('\r')
                't' -> append('\t')
                else -> append(escaped)
            }
        }
    }
}
