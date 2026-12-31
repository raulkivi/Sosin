package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.history.EncryptedTextStorage
import io.github.raulkivi.sosin.history.TextCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EncryptedTextStorageTest {
    /** Reverses the text: enough to tell stored text from readable text. */
    private class ReversingCipher : TextCipher {
        var working = true
        override fun encrypt(text: String): String? = if (working) text.reversed() else null
        override fun decrypt(encrypted: String): String? = if (working) encrypted.reversed() else null
    }

    private val inner = FakeTextStorage()
    private val cipher = ReversingCipher()
    private fun storage() = EncryptedTextStorage(inner, cipher)

    @Test
    fun `nothing stored reads as nothing`() {
        assertNull(storage().read())
    }

    @Test
    fun `written text is read back, also after a restart`() {
        storage().write("1\tSENT\t5\tSOS")
        assertEquals("1\tSENT\t5\tSOS", storage().read())
    }

    @Test
    fun `the text is not kept in readable form`() {
        storage().write("meet at the bridge")
        assertFalse(inner.read()!!.contains("meet at the bridge"))
    }

    @Test
    fun `an empty text is kept as empty, not as nothing`() {
        storage().write("")
        assertEquals("", storage().read())
    }

    @Test
    fun `text stored by an earlier version is read and then encrypted`() {
        inner.write("1\tRECEIVED\t5\tOLD MESSAGE")
        assertEquals("1\tRECEIVED\t5\tOLD MESSAGE", storage().read())
        assertFalse(inner.read()!!.contains("OLD MESSAGE"))
        assertEquals("1\tRECEIVED\t5\tOLD MESSAGE", storage().read())
    }

    @Test
    fun `earlier text stays as it is when it cannot be encrypted`() {
        inner.write("OLD MESSAGE")
        cipher.working = false
        assertEquals("OLD MESSAGE", storage().read())
        assertEquals("OLD MESSAGE", inner.read())
    }

    @Test
    fun `text that cannot be decrypted reads as nothing`() {
        storage().write("SOS")
        cipher.working = false
        assertNull(storage().read())
    }

    @Test
    fun `when encryption fails nothing readable is stored and what was there stays`() {
        storage().write("first")
        val before = inner.read()
        cipher.working = false
        storage().write("second")
        assertEquals(before, inner.read())
        cipher.working = true
        assertEquals("first", storage().read())
    }

    @Test
    fun `stored text is marked so it is never mistaken for text of an earlier version`() {
        storage().write("SOS")
        assertTrue(inner.read()!!.startsWith(EncryptedTextStorage.MARK))
    }
}
