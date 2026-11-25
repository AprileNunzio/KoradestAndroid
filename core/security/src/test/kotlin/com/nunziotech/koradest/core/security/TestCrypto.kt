package com.nunziotech.koradest.core.security

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters

object TestCrypto {
    init {
        AeadConfig.register()
    }

    fun newAead(): Aead =
        KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, RegistryConfiguration.get())
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)

    fun newMaster(): MasterAeadProvider {
        val aead = newAead()
        return MasterAeadProvider { aead }
    }
}
