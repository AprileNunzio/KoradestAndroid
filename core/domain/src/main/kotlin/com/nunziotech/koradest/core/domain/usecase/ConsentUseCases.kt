package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.repository.ConsentRepository
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveConsentsUseCase @Inject constructor(private val repository: ConsentRepository) {
    operator fun invoke(): Flow<List<ConsentRecord>> = repository.observeAll()
}

class SetConsentUseCase @Inject constructor(private val repository: ConsentRepository) {
    suspend operator fun invoke(type: ConsentType, granted: Boolean): Outcome<Unit> = repository.set(type, granted)
}
