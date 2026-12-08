package com.nunziotech.koradest.core.network

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import com.nunziotech.koradest.core.security.AeadCipher
import com.nunziotech.koradest.core.security.SecurePreferences
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class MutableClock(var now: Instant) : Clock() {
    override fun getZone() = ZoneOffset.UTC
    override fun withZone(zone: java.time.ZoneId?): Clock = this
    override fun instant(): Instant = now
}

object NetworkTestSupport {
    init {
        AeadConfig.register()
    }

    fun aead(): Aead =
        KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, RegistryConfiguration.get())
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)

    fun sessionStore(directory: File, clock: Clock, scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)): NoipaSessionStore {
        val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(directory, "session.preferences_pb") })
        return NoipaSessionStore(SecurePreferences(store, AeadCipher(aead())), clock)
    }
}
