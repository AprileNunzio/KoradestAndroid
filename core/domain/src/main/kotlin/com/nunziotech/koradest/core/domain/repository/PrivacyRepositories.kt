package com.nunziotech.koradest.core.domain.repository

import com.nunziotech.koradest.core.model.BackupSummary
import com.nunziotech.koradest.core.model.ExportFormat
import com.nunziotech.koradest.core.model.Outcome
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface OnboardingRepository {
    fun observeCompleted(): Flow<Boolean>
    suspend fun complete(): Outcome<Unit>
}

interface ExportRepository {
    suspend fun export(format: ExportFormat, passphrase: CharArray, sink: OutputStream): Outcome<Unit>
}

interface RestoreRepository {
    suspend fun inspect(passphrase: CharArray, source: InputStream): Outcome<BackupSummary>
    suspend fun restore(passphrase: CharArray, source: InputStream): Outcome<BackupSummary>
}

interface ErasureRepository {
    suspend fun eraseAll(): Outcome<Unit>
}

interface RetentionRepository {
    suspend fun purgeBefore(cutoff: LocalDate): Outcome<Int>
}
