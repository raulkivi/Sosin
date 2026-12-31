package io.github.raulkivi.sosin.history

/** Turns a text into a form that only the holder of the key can read, and back. */
interface TextCipher {
    /** The encrypted form, or null when encryption is not possible right now. */
    fun encrypt(text: String): String?

    /** The original text, or null when [encrypted] cannot be read: wrong key, changed or not encrypted. */
    fun decrypt(encrypted: String): String?
}

/**
 * Keeps the text in [inner] encrypted with [cipher], so that the stored file is unreadable without the key.
 *
 * Text stored by an earlier version of the app, which was not encrypted, is still read and is encrypted on
 * that first read. When encryption fails nothing is written: a readable text is never stored.
 */
class EncryptedTextStorage(
    private val inner: TextStorage,
    private val cipher: TextCipher,
) : TextStorage {
    override fun read(): String? {
        val stored = inner.read() ?: return null
        if (stored.startsWith(MARK)) return cipher.decrypt(stored.removePrefix(MARK))
        write(stored)
        return stored
    }

    override fun write(text: String) {
        val encrypted = cipher.encrypt(text) ?: return
        inner.write(MARK + encrypted)
    }

    companion object {
        /**
         * Starts every encrypted text. It begins with a tab, which the unencrypted format of [HistoryCodec]
         * never begins with, so the two cannot be confused.
         */
        const val MARK = "\tenc1:"
    }
}
