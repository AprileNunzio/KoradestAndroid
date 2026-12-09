package com.nunziotech.koradest.core.data.sync

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal object SyncCrypto {

    private const val KeyBytes = 32
    private const val IvBytes = 12
    private const val TagBits = 128
    private const val Transformation = "AES/GCM/NoPadding"
    private val random = SecureRandom()

    fun generateKeyBase64(): String {
        val bytes = ByteArray(KeyBytes)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun fingerprint(keyBase64: String): String {
        val raw = Base64.getUrlDecoder().decode(keyBase64)
        val digest = MessageDigest.getInstance("SHA-256").digest(raw)
        val hex = digest.take(4).joinToString("") { "%02X".format(it) }
        return "${hex.take(4)}-${hex.drop(4)}"
    }

    fun encryptFrame(plaintext: ByteArray, keyBase64: String, aad: String): ByteArray {
        val keyBytes = Base64.getUrlDecoder().decode(keyBase64)
        require(keyBytes.size == KeyBytes)
        val iv = ByteArray(IvBytes)
        random.nextBytes(iv)
        val cipher = Cipher.getInstance(Transformation)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TagBits, iv))
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintext)
        return iv + ciphertext
    }

    fun decryptFrame(frame: ByteArray, keyBase64: String, aad: String): ByteArray {
        require(frame.size > IvBytes)
        val keyBytes = Base64.getUrlDecoder().decode(keyBase64)
        require(keyBytes.size == KeyBytes)
        val iv = frame.copyOfRange(0, IvBytes)
        val ciphertext = frame.copyOfRange(IvBytes, frame.size)
        val cipher = Cipher.getInstance(Transformation)
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TagBits, iv))
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        return cipher.doFinal(ciphertext)
    }
}
