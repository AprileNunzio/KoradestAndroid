package com.nunziotech.koradest.core.security

import java.security.GeneralSecurityException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class AeadCipherTest {

    private val cipher = AeadCipher(TestCrypto.newAead())

    @Test
    fun roundTripPreservesBytes() {
        val plain = ByteArray(4096) { (it % 251).toByte() }
        val encrypted = cipher.encrypt(plain, "ctx")
        assertArrayEquals(plain, cipher.decrypt(encrypted, "ctx"))
    }

    @Test
    fun emptyPayloadRoundTrips() {
        val encrypted = cipher.encrypt(ByteArray(0), "ctx")
        assertEquals(0, cipher.decrypt(encrypted, "ctx").size)
    }

    @Test
    fun stringRoundTripKeepsUnicode() {
        val value = "Cedolino €1.234,56 – àèìòù 日本"
        assertEquals(value, cipher.decryptString(cipher.encryptString(value, "ctx"), "ctx"))
    }

    @Test
    fun ciphertextDoesNotLeakPlaintext() {
        val encrypted = cipher.encryptString("codice-segreto-12345", "ctx")
        assertFalse(encrypted.contains("segreto"))
    }

    @Test
    fun sameInputProducesDifferentCiphertexts() {
        val first = cipher.encrypt("x".toByteArray(), "ctx")
        val second = cipher.encrypt("x".toByteArray(), "ctx")
        assertFalse(first.contentEquals(second))
    }

    @Test
    fun differentAssociatedDataIsRejected() {
        val encrypted = cipher.encrypt("x".toByteArray(), "a")
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(encrypted, "b") }
    }

    @Test
    fun tamperedCiphertextIsRejected() {
        val encrypted = cipher.encrypt("payload".toByteArray(), "ctx")
        encrypted[encrypted.size / 2] = (encrypted[encrypted.size / 2].toInt() xor 0x01).toByte()
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(encrypted, "ctx") }
    }

    @Test
    fun truncatedCiphertextIsRejected() {
        val encrypted = cipher.encrypt("payload".toByteArray(), "ctx")
        assertThrows(GeneralSecurityException::class.java) {
            cipher.decrypt(encrypted.copyOf(encrypted.size - 1), "ctx")
        }
    }

    @Test
    fun otherKeyIsRejected() {
        val encrypted = cipher.encrypt("payload".toByteArray(), "ctx")
        assertThrows(GeneralSecurityException::class.java) {
            AeadCipher(TestCrypto.newAead()).decrypt(encrypted, "ctx")
        }
    }
}
