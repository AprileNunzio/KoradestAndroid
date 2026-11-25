package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.RetentionPolicy
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSettingsUseCase @Inject constructor(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = repository.observe()
}

class UpdateSettingsUseCase @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(transform: (AppSettings) -> AppSettings): Outcome<Unit> {
        var rejected: AppError.Validation? = null
        val outcome = repository.update { current ->
            val next = transform(current)
            rejected = validate(next)
            if (rejected == null) next else current
        }
        return rejected?.let { Outcome.Failure(it) } ?: outcome
    }

    private fun validate(settings: AppSettings): AppError.Validation? = when {
        settings.lockTimeoutSeconds !in AppSettings.AllowedLockTimeouts -> AppError.Validation("lockTimeoutSeconds")
        settings.retention.years != null && settings.retention.years !in RetentionPolicy.AllowedYears ->
            AppError.Validation("retention")
        else -> null
    }
}
