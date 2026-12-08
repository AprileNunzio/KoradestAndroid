package com.nunziotech.koradest.core.security

import java.io.File
import java.security.GeneralSecurityException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DatabasePassphraseProviderTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val aead = TestCrypto.newAead()

    private fun provider(name: String = "pass.bin") =
        DatabasePassphraseProvider(File(folder.root, "sec/$name"), AeadCipher(aead))

    @Test
    fun passphraseHasExpectedLengthAndIsStable() {
        val provider = provider()
        val first = provider.obtain()
        assertEquals(DatabasePassphraseProvider.PassphraseBytes, first.size)
        assertArrayEquals(first, provider.obtain())
        assertArrayEquals(first, provider().obtain())
    }

    @Test
    fun passphrasesDifferBetweenInstallations() {
        assertFalse(provider("a.bin").obtain().contentEquals(provider("b.bin").obtain()))
    }

    @Test
    fun passphraseIsNotStoredInClear() {
        val passphrase = provider().obtain()
        val stored = File(folder.root, "sec/pass.bin").readBytes()
        assertFalse(String(stored, Charsets.ISO_8859_1).contains(String(passphrase, Charsets.ISO_8859_1)))
        assertEquals(0, File(folder.root, "sec").list().orEmpty().count { it.endsWith(".tmp") })
    }

    @Test
    fun tamperedFileIsRejected() {
        val provider = provider()
        provider.obtain()
        val file = File(folder.root, "sec/pass.bin")
        val bytes = file.readBytes()
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        file.writeBytes(bytes)
        assertThrows(GeneralSecurityException::class.java) { provider.obtain() }
    }
}
