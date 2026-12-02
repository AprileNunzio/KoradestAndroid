package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.ErasureRepository
import com.nunziotech.koradest.core.domain.repository.ExportRepository
import com.nunziotech.koradest.core.domain.repository.OnboardingRepository
import com.nunziotech.koradest.core.domain.repository.RestoreRepository
import com.nunziotech.koradest.core.domain.repository.RetentionRepository
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.AuditLogEntry
import com.nunziotech.koradest.core.model.BackupSummary
import com.nunziotech.koradest.core.model.ExportFormat
import com.nunziotech.koradest.core.model.Outcome
import java.io.InputStream
import java.io.OutputStream
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ObserveOnboardingUseCase @Inject constructor(private val repository: OnboardingRepository) {
    operator fun invoke(): Flow<Boolean> = repository.observeCompleted()
}

class CompleteOnboardingUseCase @Inject constructor(private val repository: OnboardingRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.complete()
}

class ObserveAuditLogUseCase @Inject constructor(private val repository: AuditRepository) {
    operator fun invoke(limit: Int = DefaultLimit): Flow<List<AuditLogEntry>> = repository.observeRecent(limit)

    companion object {
        const val DefaultLimit = 200
    }
}

class ExportDataUseCase @Inject constructor(private val repository: ExportRepository) {
    suspend operator fun invoke(format: ExportFormat, passphrase: CharArray, sink: OutputStream): Outcome<Unit> {
        if (passphrase.size < MinPassphraseLength) {
            passphrase.fill('\u0000')
            return Outcome.Failure(AppError.Validation(PassphraseField))
        }
        return repository.export(format, passphrase, sink)
    }

    companion object {
        const val MinPassphraseLength = 12
        const val PassphraseField = "passphrase"
    }
}

class InspectBackupUseCase @Inject constructor(private val repository: RestoreRepository) {
    suspend operator fun invoke(passphrase: CharArray, source: InputStream): Outcome<BackupSummary> {
        if (passphrase.isEmpty()) {
            passphrase.fill('\u0000')
            return Outcome.Failure(AppError.Validation(ExportDataUseCase.PassphraseField))
        }
        return repository.inspect(passphrase, source)
    }
}

class RestoreBackupUseCase @Inject constructor(private val repository: RestoreRepository) {
    suspend operator fun invoke(passphrase: CharArray, source: InputStream): Outcome<BackupSummary> {
        if (passphrase.isEmpty()) {
            passphrase.fill('\u0000')
            return Outcome.Failure(AppError.Validation(ExportDataUseCase.PassphraseField))
        }
        return repository.restore(passphrase, source)
    }
}

class EraseAllDataUseCase @Inject constructor(private val repository: ErasureRepository) {
    suspend operator fun invoke(): Outcome<Unit> = repository.eraseAll()
}

class ApplyRetentionUseCase @Inject constructor(
    private val settings: SettingsRepository,
    private val repository: RetentionRepository,
    private val audit: AuditRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(): Outcome<Int> {
        val years = settings.observe().first().retention.years ?: return Outcome.Success(0)
        val cutoff = LocalDate.now(clock).minusYears(years.toLong())
        val outcome = repository.purgeBefore(cutoff)
        if (outcome is Outcome.Success && outcome.value > 0) {
            audit.record(AuditAction.RETENTION_PURGE, "before:$cutoff")
        }
        return outcome
    }
}

class RecordAuditUseCase @Inject constructor(private val repository: AuditRepository) {
    suspend operator fun invoke(action: AuditAction, subject: String) = repository.record(action, subject)
}
