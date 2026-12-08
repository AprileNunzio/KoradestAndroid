package com.nunziotech.koradest.core.security

import java.io.File
import java.io.IOException
import java.security.SecureRandom
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StreamingFileCipherTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val cipher by lazy {
        StreamingFileCipher(
            KeysetVault(File(folder.root, "keysets"), TestCrypto.newMaster()).streamingAead("files"),
        )
    }

    private fun randomBytes(size: Int) = ByteArray(size).also(SecureRandom()::nextBytes)

    @Test
    fun largeFileRoundTrips() {
        val plain = randomBytes(3 * 1024 * 1024 + 17)
        val target = File(folder.root, "out/cedolino.enc")
        cipher.encrypt(plain.inputStream(), target, "pdf")
        assertArrayEquals(plain, cipher.readDecrypted(target, "pdf"))
    }

    @Test
    fun ciphertextOnDiskDoesNotContainPlaintext() {
        val marker = "%PDF-1.7 DATI-RISERVATI".toByteArray()
        val target = File(folder.root, "doc.enc")
        cipher.encrypt((marker + randomBytes(2048)).inputStream(), target, "pdf")
        val onDisk = String(target.readBytes(), Charsets.ISO_8859_1)
        assertFalse(onDisk.contains("DATI-RISERVATI"))
        assertFalse(onDisk.contains("%PDF"))
    }

    @Test
    fun emptyFileRoundTrips() {
        val target = File(folder.root, "empty.enc")
        cipher.encrypt(ByteArray(0).inputStream(), target, "pdf")
        assertEquals(0, cipher.readDecrypted(target, "pdf").size)
    }

    @Test
    fun wrongAssociatedDataIsRejected() {
        val target = File(folder.root, "doc.enc")
        cipher.encrypt(randomBytes(1024).inputStream(), target, "pdf-a")
        assertThrows(IOException::class.java) { cipher.readDecrypted(target, "pdf-b") }
    }

    @Test
    fun truncatedFileIsRejected() {
        val target = File(folder.root, "doc.enc")
        cipher.encrypt(randomBytes(20_000).inputStream(), target, "pdf")
        val bytes = target.readBytes()
        target.writeBytes(bytes.copyOf(bytes.size - 100))
        assertThrows(IOException::class.java) { cipher.readDecrypted(target, "pdf") }
    }

    @Test
    fun flippedByteIsRejected() {
        val target = File(folder.root, "doc.enc")
        cipher.encrypt(randomBytes(20_000).inputStream(), target, "pdf")
        val bytes = target.readBytes()
        bytes[bytes.size / 2] = (bytes[bytes.size / 2].toInt() xor 0x01).toByte()
        target.writeBytes(bytes)
        assertThrows(IOException::class.java) { cipher.readDecrypted(target, "pdf") }
    }

    @Test
    fun failedEncryptionLeavesNoPartialFiles() {
        val failing = object : java.io.InputStream() {
            private var served = false
            override fun read(): Int = if (served) throw IOException("boom") else 1.also { served = true }
        }
        val directory = File(folder.root, "partial")
        assertThrows(IOException::class.java) {
            cipher.encrypt(failing, File(directory, "doc.enc"), "pdf")
        }
        assertEquals(0, directory.list().orEmpty().size)
    }

    @Test
    fun otherKeyIsRejected() {
        val target = File(folder.root, "doc.enc")
        cipher.encrypt(randomBytes(1024).inputStream(), target, "pdf")
        val other = StreamingFileCipher(
            KeysetVault(File(folder.root, "other"), TestCrypto.newMaster()).streamingAead("files"),
        )
        assertThrows(IOException::class.java) { other.readDecrypted(target, "pdf") }
    }
}
