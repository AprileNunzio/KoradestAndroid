package com.nunziotech.koradest.core.security

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.SecureRandom

class DatabasePassphraseProvider(
    private val file: File,
    private val cipher: AeadCipher,
    private val random: SecureRandom = SecureRandom(),
) {
    @Synchronized
    fun obtain(): ByteArray {
        if (file.exists()) {
            return cipher.decrypt(file.readBytes(), AssociatedData)
        }
        val passphrase = ByteArray(PassphraseBytes).also(random::nextBytes)
        persist(cipher.encrypt(passphrase, AssociatedData))
        return passphrase
    }

    private fun persist(bytes: ByteArray) {
        val parent = checkNotNull(file.parentFile) { "passphrase file without parent" }
        check(parent.exists() || parent.mkdirs()) { "directory unavailable" }
        val temporary = File(parent, "${file.name}.tmp")
        temporary.writeBytes(bytes)
        Files.move(
            temporary.toPath(),
            file.toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING,
        )
    }

    companion object {
        const val PassphraseBytes = 32
        const val AssociatedData = "koradest.database.passphrase"
    }
}
