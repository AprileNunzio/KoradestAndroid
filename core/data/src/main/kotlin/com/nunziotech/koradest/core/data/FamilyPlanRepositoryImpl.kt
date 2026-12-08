package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.security.SecureFiles
import com.nunziotech.koradest.core.security.StreamingFileCipher
import java.io.File
import java.io.IOException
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
internal class FamilyPlanRepositoryImpl @Inject constructor(
    private val cipher: StreamingFileCipher,
    @SecureFiles private val secureDirectory: File,
) : FamilyPlanRepository {

    private val state = MutableStateFlow<FamilyPlan?>(null)
    private val mutex = Mutex()
    private val format = Json { ignoreUnknownKeys = true }
    private var trusted = false
    private val file: File
        get() = File(secureDirectory, FileName)

    override fun observe(): Flow<FamilyPlan> = state
        .onStart { mutex.withLock { if (state.value == null) state.value = loadOrEmpty() } }
        .filterNotNull()

    override suspend fun update(transform: (FamilyPlan) -> FamilyPlan): Outcome<Unit> = mutex.withLock {
        guardedStorage {
            val current = state.value?.takeIf { trusted } ?: load()
            val updated = transform(current)
            withContext(Dispatchers.IO) {
                val bytes = format.encodeToString(FamilyPlan.serializer(), updated).toByteArray(Charsets.UTF_8)
                cipher.encrypt(bytes.inputStream(), file, AssociatedData)
            }
            trusted = true
            state.value = updated
        }
    }

    private suspend fun loadOrEmpty(): FamilyPlan {
        var loaded = FamilyPlan()
        trusted = guardedStorage { loaded = load() } is Outcome.Success
        return loaded
    }

    private suspend fun load(): FamilyPlan = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            FamilyPlan()
        } else {
            val text = cipher.readDecrypted(file, AssociatedData).toString(Charsets.UTF_8)
            try {
                format.decodeFromString(FamilyPlan.serializer(), text)
            } catch (error: SerializationException) {
                throw IOException("unreadable budget plan", error)
            }
        }
    }

    private companion object {
        const val FileName = "budget/plan.enc"
        const val AssociatedData = "budget:plan"
    }
}
