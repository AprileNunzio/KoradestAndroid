package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.repository.VaultRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.VaultCategory
import com.nunziotech.koradest.core.model.VaultDocument
import com.nunziotech.koradest.core.security.SecureFiles
import com.nunziotech.koradest.core.security.SecurePreferences
import com.nunziotech.koradest.core.security.StreamingFileCipher
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.time.Clock
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Singleton
internal class VaultRepositoryImpl @Inject constructor(
    private val preferences: SecurePreferences,
    private val cipher: StreamingFileCipher,
    @SecureFiles private val secureDirectory: File,
    private val clock: Clock,
) : VaultRepository {

    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(VaultDocument.serializer())

    override fun observeAll(): Flow<List<VaultDocument>> = preferences.observeString(IndexKey).map { raw ->
        decode(raw).sortedWith(compareBy<VaultDocument> { it.expiresOn ?: LocalDate.MAX }.thenByDescending { it.addedOn })
    }

    override suspend fun add(
        title: String,
        category: VaultCategory,
        expiresOn: LocalDate?,
        mimeType: String,
        notes: String,
        bytes: ByteArray,
    ): Outcome<VaultDocument> = mutex.withLock {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || bytes.isEmpty()) return Outcome.Failure(AppError.Validation("title"))
        val id = UUID.randomUUID().toString()
        val target = fileFor(id)
        try {
            withContext(Dispatchers.IO) {
                target.parentFile?.mkdirs()
                cipher.encrypt(bytes.inputStream(), target, "vault:$id")
            }
            val doc = VaultDocument(
                id = id,
                title = cleanTitle.take(120),
                category = category,
                addedOn = LocalDate.now(clock),
                expiresOn = expiresOn,
                mimeType = mimeType.ifBlank { "application/pdf" },
                sizeBytes = bytes.size.toLong(),
                notes = notes.trim().take(300),
            )
            val updated = decode(preferences.getString(IndexKey)) + doc
            preferences.putString(IndexKey, json.encodeToString(serializer, updated))
            Outcome.Success(doc)
        } catch (_: GeneralSecurityException) {
            target.delete()
            Outcome.Failure(AppError.Security)
        } catch (_: IOException) {
            target.delete()
            Outcome.Failure(AppError.Storage)
        }
    }

    override suspend fun readBytes(id: String): Outcome<ByteArray> = withContext(Dispatchers.IO) {
        val target = fileFor(id)
        if (!target.exists()) return@withContext Outcome.Failure(AppError.Storage)
        try {
            Outcome.Success(cipher.readDecrypted(target, "vault:$id"))
        } catch (_: GeneralSecurityException) {
            Outcome.Failure(AppError.Security)
        } catch (_: IOException) {
            Outcome.Failure(AppError.Storage)
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> = mutex.withLock {
        guardedStorage {
            val updated = decode(preferences.getString(IndexKey)).filterNot { it.id == id }
            preferences.putString(IndexKey, json.encodeToString(serializer, updated))
            withContext(Dispatchers.IO) { fileFor(id).delete() }
            Unit
        }
    }

    override suspend fun replaceAll(
        documents: List<VaultDocument>,
        files: Map<String, ByteArray>,
    ): Outcome<Unit> = mutex.withLock {
        try {
            val restoredDocs = mutableListOf<VaultDocument>()
            withContext(Dispatchers.IO) {
                val folder = File(secureDirectory, Folder)
                if (folder.exists()) folder.deleteRecursively()
                if (documents.isNotEmpty()) folder.mkdirs()
                documents.forEach { doc ->
                    val rawBytes = files[doc.id] ?: return@forEach
                    val target = fileFor(doc.id)
                    target.parentFile?.mkdirs()
                    cipher.encrypt(rawBytes.inputStream(), target, "vault:${doc.id}")
                    restoredDocs += doc
                }
            }
            preferences.putString(IndexKey, json.encodeToString(serializer, restoredDocs))
            Outcome.Success(Unit)
        } catch (_: GeneralSecurityException) {
            Outcome.Failure(AppError.Security)
        } catch (_: IOException) {
            Outcome.Failure(AppError.Storage)
        }
    }

    private fun fileFor(id: String): File = File(File(secureDirectory, Folder), "$id.enc")

    private fun decode(raw: String?): List<VaultDocument> =
        if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            try {
                json.decodeFromString(serializer, raw)
            } catch (_: SerializationException) {
                emptyList()
            } catch (_: IllegalArgumentException) {
                emptyList()
            }
        }

    private companion object {
        const val IndexKey = "vault.index.v1"
        const val Folder = "vault"
    }
}
