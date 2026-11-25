package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.repository.SchoolRepository
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SchoolProfile
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveSchoolProfileUseCase @Inject constructor(private val repository: SchoolRepository) {
    operator fun invoke(): Flow<SchoolProfile?> = repository.observe()
}

class SaveSchoolProfileUseCase @Inject constructor(private val repository: SchoolRepository) {
    suspend operator fun invoke(profile: SchoolProfile): Outcome<Unit> {
        val error = SchoolProfile.validate(profile)
        return if (error != null) Outcome.Failure(error) else repository.save(profile)
    }
}
