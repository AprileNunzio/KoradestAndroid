package com.nunziotech.koradest.core.security

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.StreamingAead
import com.google.crypto.tink.TinkProtoKeysetFormat
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import com.google.crypto.tink.streamingaead.PredefinedStreamingAeadParameters
import com.google.crypto.tink.streamingaead.StreamingAeadConfig
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class KeysetVault(
    private val directory: File,
    private val master: MasterAeadProvider,
) {
    init {
        AeadConfig.register()
        StreamingAeadConfig.register()
    }

    @Synchronized
    fun aead(name: String): Aead =
        handle(name, create = { KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, RegistryConfiguration.get()) })
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)

    @Synchronized
    fun streamingAead(name: String): StreamingAead =
        handle(name, create = { KeysetHandle.generateNew(PredefinedStreamingAeadParameters.AES256_GCM_HKDF_4KB, RegistryConfiguration.get()) })
            .getPrimitive(RegistryConfiguration.get(), StreamingAead::class.java)

    @Synchronized
    fun delete(name: String): Boolean = fileFor(name).delete()

    private fun handle(name: String, create: () -> KeysetHandle): KeysetHandle {
        require(NamePattern.matches(name)) { "invalid keyset name" }
        val masterAead = master.aead()
        val associatedData = associatedData(name)
        val file = fileFor(name)
        if (file.exists()) {
            return TinkProtoKeysetFormat.parseEncryptedKeyset(file.readBytes(), masterAead, associatedData, RegistryConfiguration.get())
        }
        val created = create()
        val serialized = TinkProtoKeysetFormat.serializeEncryptedKeyset(created, masterAead, associatedData, RegistryConfiguration.get())
        persist(file, serialized)
        return created
    }

    private fun persist(target: File, bytes: ByteArray) {
        check(directory.exists() || directory.mkdirs()) { "keyset directory unavailable" }
        val temporary = File(directory, "${target.name}.tmp")
        temporary.writeBytes(bytes)
        Files.move(
            temporary.toPath(),
            target.toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING,
        )
    }

    private fun fileFor(name: String) = File(directory, "$name.keyset")

    private fun associatedData(name: String) = "koradest.keyset:$name".toByteArray(Charsets.UTF_8)

    private companion object {
        val NamePattern = Regex("^[a-z0-9_]{1,48}$")
    }
}
