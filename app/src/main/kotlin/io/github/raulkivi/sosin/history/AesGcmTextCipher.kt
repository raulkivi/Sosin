package io.github.raulkivi.sosin.history

import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-GCM with a new random nonce for every text; the result is the nonce followed by the ciphertext, in Base64.
 * GCM also detects any change to the stored text. [key] is asked for on every use, so it may be created lazily.
 */
class AesGcmTextCipher(private val key: () -> SecretKey) : TextCipher {
    override fun encrypt(text: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key()) // the cipher picks the nonce; the Android Keystore requires that
        val nonce = cipher.iv
        check(nonce.size == NONCE_BYTES)
        Base64.getEncoder().encodeToString(nonce + cipher.doFinal(text.toByteArray(Charsets.UTF_8)))
    }.getOrNull()

    override fun decrypt(encrypted: String): String? = runCatching {
        val bytes = Base64.getDecoder().decode(encrypted)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, bytes, 0, NONCE_BYTES))
        String(cipher.doFinal(bytes, NONCE_BYTES, bytes.size - NONCE_BYTES), Charsets.UTF_8)
    }.getOrNull()

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val NONCE_BYTES = 12
        const val TAG_BITS = 128
    }
}
