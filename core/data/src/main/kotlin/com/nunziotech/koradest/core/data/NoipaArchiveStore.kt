package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.security.SecureFiles
import com.nunziotech.koradest.core.security.StreamingFileCipher
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Singleton
internal class NoipaArchiveStore @Inject constructor(
    private val cipher: StreamingFileCipher,
    @SecureFiles private val secureDirectory: File,
) {
    private val state = MutableStateFlow<NoipaArchive?>(null)
    private val mutex = Mutex()
    private val format = Json { ignoreUnknownKeys = true }
    private val file: File
        get() = File(secureDirectory, FileName)

    fun observe(): Flow<NoipaArchive> = state.onStart { read() }.filterNotNull()

    suspend fun read(): NoipaArchive = mutex.withLock { current() }

    suspend fun update(transform: (NoipaArchive) -> NoipaArchive) {
        mutex.withLock {
            val updated = transform(current())
            withContext(Dispatchers.IO) {
                val bytes = format.encodeToString(NoipaArchive.serializer(), updated).toByteArray(Charsets.UTF_8)
                cipher.encrypt(bytes.inputStream(), file, AssociatedData)
            }
            state.value = updated
        }
    }

    private suspend fun current(): NoipaArchive = state.value ?: load().also { state.value = it }

    private suspend fun load(): NoipaArchive = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            NoipaArchive()
        } else {
            try {
                format.decodeFromString(
                    NoipaArchive.serializer(),
                    cipher.readDecrypted(file, AssociatedData).toString(Charsets.UTF_8),
                )
            } catch (_: IOException) {
                NoipaArchive()
            } catch (_: GeneralSecurityException) {
                NoipaArchive()
            } catch (_: SerializationException) {
                NoipaArchive()
            }
        }
    }

    private companion object {
        const val FileName = "noipa/archive.enc"
        const val AssociatedData = "noipa:archive"
    }
}
