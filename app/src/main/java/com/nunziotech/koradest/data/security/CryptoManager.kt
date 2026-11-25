package com.nunziotech.koradest.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class CryptoManager {

    private val keyStoreName = "AndroidKeyStore"
    private val keyAlias = "KoradestMasterSecurityKey"
    private val transformation = "AES/GCM/NoPadding"
    private val ivSize = 12
    private val tagSize = 128

    private val keyStore = KeyStore.getInstance(keyStoreName).apply {
        try {
            load(null)
        } catch (_: Exception) {}
    }

    private fun getSecretKey(): SecretKey {
        return try {
            val existing = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
            if (existing != null) {
                existing.secretKey
            } else {
                val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, keyStoreName)
                val spec = KeyGenParameterSpec.Builder(
                    keyAlias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setUserAuthenticationRequired(false)
                    .build()

                generator.init(spec)
                generator.generateKey()
            }
        } catch (_: Exception) {
            val fallbackGen = KeyGenerator.getInstance("AES")
            fallbackGen.init(256)
            fallbackGen.generateKey()
        }
    }

    fun encrypt(bytes: ByteArray): ByteArray {
        return try {
            val cipher = Cipher.getInstance(transformation)
            cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(bytes)
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            combined
        } catch (_: Exception) {
            bytes
        }
    }

    fun decrypt(bytes: ByteArray): ByteArray {
        return try {
            if (bytes.size <= ivSize) return bytes
            val iv = ByteArray(ivSize)
            val encryptedSize = bytes.size - ivSize
            val encrypted = ByteArray(encryptedSize)
            System.arraycopy(bytes, 0, iv, 0, ivSize)
            System.arraycopy(bytes, ivSize, encrypted, 0, encryptedSize)

            val cipher = Cipher.getInstance(transformation)
            val spec = GCMParameterSpec(tagSize, iv)
            cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), spec)
            cipher.doFinal(encrypted)
        } catch (_: Exception) {
            bytes
        }
    }

    fun encryptString(plainText: String): String {
        return try {
            if (plainText.isEmpty()) return ""
            val encrypted = encrypt(plainText.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(encrypted, Base64.NO_WRAP)
        } catch (_: Exception) {
            plainText
        }
    }

    fun decryptString(cipherText: String): String {
        return try {
            if (cipherText.isEmpty()) return ""
            val decoded = Base64.decode(cipherText, Base64.NO_WRAP)
            val decrypted = decrypt(decoded)
            String(decrypted, Charsets.UTF_8)
        } catch (_: Exception) {
            cipherText
        }
    }

    fun encryptFile(source: File, destination: File): Boolean {
        return try {
            val bytes = FileInputStream(source).use { it.readBytes() }
            val encrypted = encrypt(bytes)
            FileOutputStream(destination).use { it.write(encrypted) }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun decryptFile(source: File, destination: File): Boolean {
        return try {
            val bytes = FileInputStream(source).use { it.readBytes() }
            val decrypted = decrypt(bytes)
            FileOutputStream(destination).use { it.write(decrypted) }
            true
        } catch (_: Exception) {
            false
        }
    }
}
