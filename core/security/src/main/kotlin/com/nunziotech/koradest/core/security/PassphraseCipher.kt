package com.nunziotech.koradest.core.security

import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class PassphraseCipher(
    private val iterations: Int = DefaultIterations,
    private val random: SecureRandom = SecureRandom(),
) {
    init {
        require(iterations >= MinIterations) { "iterations below minimum" }
    }

    fun encrypt(plaintext: ByteArray, passphrase: CharArray): ByteArray {
        val salt = ByteArray(SaltBytes).also(random::nextBytes)
        val nonce = ByteArray(NonceBytes).also(random::nextBytes)
        val header = header(iterations, salt, nonce)
        val key = deriveKey(passphrase, salt, iterations)
        try {
            val cipher = Cipher.getInstance(Transformation)
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, Algorithm), GCMParameterSpec(TagBits, nonce))
            cipher.updateAAD(header)
            return header + cipher.doFinal(plaintext)
        } finally {
            key.fill(0)
        }
    }

    fun decrypt(container: ByteArray, passphrase: CharArray): ByteArray {
        if (container.size < HeaderBytes + TagBits / Byte.SIZE_BITS) throw GeneralSecurityException("container too short")
        val buffer = ByteBuffer.wrap(container)
        val magic = ByteArray(Magic.size).also(buffer::get)
        if (!magic.contentEquals(Magic)) throw GeneralSecurityException("unknown container")
        val storedIterations = buffer.int
        if (storedIterations < MinIterations || storedIterations > MaxIterations) {
            throw GeneralSecurityException("iterations out of range")
        }
        val salt = ByteArray(SaltBytes).also(buffer::get)
        val nonce = ByteArray(NonceBytes).also(buffer::get)
        val key = deriveKey(passphrase, salt, storedIterations)
        try {
            val cipher = Cipher.getInstance(Transformation)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, Algorithm), GCMParameterSpec(TagBits, nonce))
            cipher.updateAAD(container, 0, HeaderBytes)
            return cipher.doFinal(container, HeaderBytes, container.size - HeaderBytes)
        } finally {
            key.fill(0)
        }
    }

    private fun header(iterations: Int, salt: ByteArray, nonce: ByteArray): ByteArray =
        ByteBuffer.allocate(HeaderBytes).put(Magic).putInt(iterations).put(salt).put(nonce).array()

    private fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(passphrase, salt, iterations, KeyBits)
        try {
            return SecretKeyFactory.getInstance(Kdf).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val DefaultIterations = 600_000
        const val MinIterations = 100_000
        const val MaxIterations = 10_000_000
        const val MinPassphraseLength = 12
        private val Magic = byteArrayOf('K'.code.toByte(), 'D'.code.toByte(), 'X'.code.toByte(), '1'.code.toByte())
        private const val SaltBytes = 16
        private const val NonceBytes = 12
        private const val TagBits = 128
        private const val KeyBits = 256
        private const val HeaderBytes = 4 + 4 + SaltBytes + NonceBytes
        private const val Kdf = "PBKDF2WithHmacSHA512"
        private const val Algorithm = "AES"
        private const val Transformation = "AES/GCM/NoPadding"
    }
}
