package com.nunziotech.koradest.core.security

import java.io.File
import java.security.GeneralSecurityException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class KeysetVaultTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val master = TestCrypto.newMaster()

    private fun vault(directory: File = File(folder.root, "keysets"), provider: MasterAeadProvider = master) =
        KeysetVault(directory, provider)

    @Test
    fun keysetIsPersistedAndReusableAcrossInstances() {
        val ciphertext = AeadCipher(vault().aead("prefs")).encrypt("dato".toByteArray(), "ad")
        val reloaded = AeadCipher(vault().aead("prefs"))
        assertArrayEquals("dato".toByteArray(), reloaded.decrypt(ciphertext, "ad"))
    }

    @Test
    fun differentNamesHaveIndependentKeys() {
        val vault = vault()
        val ciphertext = AeadCipher(vault.aead("one")).encrypt("dato".toByteArray(), "ad")
        assertThrows(GeneralSecurityException::class.java) {
            AeadCipher(vault.aead("two")).decrypt(ciphertext, "ad")
        }
    }

    @Test
    fun persistedKeysetIsNotReadableWithAnotherMaster() {
        vault().aead("prefs")
        assertThrows(GeneralSecurityException::class.java) {
            vault(provider = TestCrypto.newMaster()).aead("prefs")
        }
    }

    @Test
    fun persistedKeysetIsBoundToItsName() {
        val directory = File(folder.root, "keysets")
        val vault = vault(directory)
        vault.aead("source")
        File(directory, "source.keyset").copyTo(File(directory, "target.keyset"))
        assertThrows(GeneralSecurityException::class.java) { vault.aead("target") }
    }

    @Test
    fun tamperedKeysetFileIsRejected() {
        val directory = File(folder.root, "keysets")
        vault(directory).aead("prefs")
        val file = File(directory, "prefs.keyset")
        val bytes = file.readBytes()
        bytes[bytes.size - 3] = (bytes[bytes.size - 3].toInt() xor 0x7F).toByte()
        file.writeBytes(bytes)
        assertThrows(GeneralSecurityException::class.java) { vault(directory).aead("prefs") }
    }

    @Test
    fun invalidNamesAreRejected() {
        val vault = vault()
        listOf("", "../escape", "UPPER", "with space", "a".repeat(49)).forEach { name ->
            assertThrows(IllegalArgumentException::class.java) { vault.aead(name) }
        }
    }

    @Test
    fun noTemporaryFilesRemainAndDeleteRemovesKeyset() {
        val directory = File(folder.root, "keysets")
        val vault = vault(directory)
        vault.streamingAead("files")
        assertEquals(listOf("files.keyset"), directory.list().orEmpty().toList())
        assertTrue(vault.delete("files"))
        assertFalse(File(directory, "files.keyset").exists())
    }
}
