package io.github.raulkivi.sosin

import io.github.raulkivi.sosin.history.AesGcmTextCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class AesGcmTextCipherTest {
    private fun newKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val key = newKey()
    private val cipher = AesGcmTextCipher { key }

    @Test
    fun `encrypted text decrypts to the original, including letters outside ASCII`() {
        val text = "1\tSENT\t5\tTERE ÕÄÖÜ\n2\tRECEIVED\t6\tSOS"
        assertEquals(text, cipher.decrypt(cipher.encrypt(text)!!))
    }

    @Test
    fun `an empty text can be encrypted`() {
        assertEquals("", cipher.decrypt(cipher.encrypt("")!!))
    }

    @Test
    fun `the encrypted form does not contain the text`() {
        assertFalse(cipher.encrypt("meet at the bridge")!!.contains("meet"))
    }

    @Test
    fun `the same text encrypts differently every time`() {
        assertNotEquals(cipher.encrypt("SOS"), cipher.encrypt("SOS"))
    }

    @Test
    fun `changed encrypted text is refused`() {
        val encrypted = cipher.encrypt("SOS")!!
        val last = encrypted.last()
        val changed = encrypted.dropLast(1) + if (last == 'A') 'B' else 'A'
        assertNull(cipher.decrypt(changed))
    }

    @Test
    fun `text encrypted with another key is refused`() {
        val other = newKey()
        assertNull(AesGcmTextCipher { other }.decrypt(cipher.encrypt("SOS")!!))
    }

    @Test
    fun `text that is not encrypted at all is refused`() {
        assertNull(cipher.decrypt("not encrypted"))
        assertNull(cipher.decrypt(""))
    }

    @Test
    fun `a key that is not available gives nothing instead of failing`() {
        val broken = AesGcmTextCipher { error("no key") }
        assertNull(broken.encrypt("SOS"))
        assertNull(broken.decrypt(cipher.encrypt("SOS")!!))
    }
}
