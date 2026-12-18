package com.nunziotech.koradest.core.security

import com.google.crypto.tink.StreamingAead
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class StreamingFileCipher(source: () -> StreamingAead) {

    constructor(streamingAead: StreamingAead) : this({ streamingAead })

    private val streamingAead: StreamingAead by lazy(source)

    fun encrypt(source: InputStream, target: File, associatedData: String) {
        val parent = checkNotNull(target.parentFile) { "target without parent" }
        check(parent.exists() || parent.mkdirs()) { "directory unavailable" }
        val temporary = File(parent, "${target.name}.tmp")
        try {
            streamingAead.newEncryptingStream(
                temporary.outputStream(),
                associatedData.toByteArray(Charsets.UTF_8),
            ).use { sink -> source.copyTo(sink) }
            Files.move(
                temporary.toPath(),
                target.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
        } finally {
            temporary.delete()
        }
    }

    fun openDecrypted(file: File, associatedData: String): InputStream =
        streamingAead.newDecryptingStream(
            file.inputStream(),
            associatedData.toByteArray(Charsets.UTF_8),
        )

    fun readDecrypted(file: File, associatedData: String): ByteArray =
        openDecrypted(file, associatedData).use { it.readBytes() }
}
