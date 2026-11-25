package com.nunziotech.koradest.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import com.google.crypto.tink.Aead
import com.google.crypto.tink.integration.android.AndroidKeystoreKmsClient
import java.security.KeyStore
import javax.crypto.KeyGenerator

class KeystoreMasterAeadProvider(private val alias: String) : MasterAeadProvider {

    @Synchronized
    override fun aead(): Aead {
        ensureKey()
        return AndroidKeystoreKmsClient().getAead("$KeyUriPrefix$alias")
    }

    private fun ensureKey() {
        val keyStore = KeyStore.getInstance(Provider).apply { load(null) }
        if (keyStore.containsAlias(alias)) return
        try {
            generate(strongBox = true)
        } catch (_: StrongBoxUnavailableException) {
            generate(strongBox = false)
        }
    }

    private fun generate(strongBox: Boolean) {
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setKeySize(KeySizeBits)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .setUnlockedDeviceRequired(true)
            .setIsStrongBoxBacked(strongBox)
            .build()
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, Provider).run {
            init(spec)
            generateKey()
        }
    }

    companion object {
        const val Provider = "AndroidKeyStore"
        const val KeyUriPrefix = "android-keystore://"
        private const val KeySizeBits = 256

        fun delete(alias: String) {
            val keyStore = KeyStore.getInstance(Provider).apply { load(null) }
            if (keyStore.containsAlias(alias)) keyStore.deleteEntry(alias)
        }
    }
}
