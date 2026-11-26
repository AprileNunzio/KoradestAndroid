package com.nunziotech.koradest.core.security

import java.security.GeneralSecurityException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PassphraseCipherTest {

    private val cipher = PassphraseCipher(iterations = PassphraseCipher.MinIterations)
    private val passphrase = "correct horse battery".toCharArray()
    private val plain = "{\"school\":\"IC Test\"}".toByteArray()

    @Test
    fun roundTrips() {
        val container = cipher.encrypt(plain, passphrase.copyOf())
        assertArrayEquals(plain, cipher.decrypt(container, passphrase.copyOf()))
    }

    @Test
    fun ciphertextHidesPlaintextAndIsRandomized() {
        val first = cipher.encrypt(plain, passphrase.copyOf())
        val second = cipher.encrypt(plain, passphrase.copyOf())
        assertFalse(String(first, Charsets.ISO_8859_1).contains("IC Test"))
        assertFalse(first.contentEquals(second))
    }

    @Test
    fun wrongPassphraseIsRejected() {
        val container = cipher.encrypt(plain, passphrase.copyOf())
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(container, "wrong passphrase!".toCharArray()) }
    }

    @Test
    fun tamperedCiphertextIsRejected() {
        val container = cipher.encrypt(plain, passphrase.copyOf())
        container[container.size - 1] = (container[container.size - 1].toInt() xor 1).toByte()
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(container, passphrase.copyOf()) }
    }

    @Test
    fun tamperedHeaderIsRejected() {
        val container = cipher.encrypt(plain, passphrase.copyOf())
        container[10] = (container[10].toInt() xor 1).toByte()
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(container, passphrase.copyOf()) }
    }

    @Test
    fun truncatedAndForeignContainersAreRejected() {
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(ByteArray(10), passphrase.copyOf()) }
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(ByteArray(80), passphrase.copyOf()) }
    }

    @Test
    fun excessiveIterationCountInHeaderIsRejected() {
        val container = cipher.encrypt(plain, passphrase.copyOf())
        container[4] = 0x7f
        assertThrows(GeneralSecurityException::class.java) { cipher.decrypt(container, passphrase.copyOf()) }
    }

    @Test
    fun weakIterationCountIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { PassphraseCipher(iterations = 1_000) }
        assertTrue(PassphraseCipher.DefaultIterations >= 600_000)
    }
}
