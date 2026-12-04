package com.nunziotech.koradest.core.domain.repository

import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.VaultCategory
import com.nunziotech.koradest.core.model.VaultDocument
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface VaultRepository {
    fun observeAll(): Flow<List<VaultDocument>>
    suspend fun add(
        title: String,
        category: VaultCategory,
        expiresOn: LocalDate?,
        mimeType: String,
        notes: String,
        bytes: ByteArray,
    ): Outcome<VaultDocument>
    suspend fun readBytes(id: String): Outcome<ByteArray>
    suspend fun delete(id: String): Outcome<Unit>
    suspend fun replaceAll(documents: List<VaultDocument>, files: Map<String, ByteArray>): Outcome<Unit> =
        Outcome.Success(Unit)
}
