package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.ConsentRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import com.nunziotech.koradest.core.domain.calc.compliance.ServiceCoverage

class ObserveAbsencesUseCase @Inject constructor(private val repository: AbsenceRepository) {
    operator fun invoke(): Flow<List<Absence>> = repository.observeAll()
}

class SaveAbsenceUseCase @Inject constructor(
    private val repository: AbsenceRepository,
    private val consents: ConsentRepository,
    private val currentService: CurrentServiceSource,
    private val clock: Clock,
) {
    suspend operator fun invoke(absence: Absence): Outcome<Unit> {
        Absence.validate(absence)?.let { return Outcome.Failure(it) }
        val today = LocalDate.now(clock)
        if (!ServiceCoverage.isInService(currentService.observe().first(), today)) {
            return Outcome.Failure(AppError.Validation(NoActiveContractField))
        }
        val intervals = currentService.observeServiceIntervals().first()
        if (intervals.isNotEmpty() && !ServiceCoverage.covers(intervals, absence.startDate, absence.endDate)) {
            return Outcome.Failure(AppError.Validation(OutsideServiceField))
        }
        if (absence.category.isHealthData && !consents.isGranted(ConsentType.HEALTH_DATA)) {
            return Outcome.Failure(AppError.ConsentMissing)
        }
        return repository.save(absence)
    }

    companion object {
        const val NoActiveContractField = "noActiveContract"
        const val OutsideServiceField = "outsideService"
    }
}

class DeleteAbsenceUseCase @Inject constructor(private val repository: AbsenceRepository) {
    suspend operator fun invoke(id: String): Outcome<Unit> = repository.delete(id)
}

class ObserveSickLeaveStatsUseCase @Inject constructor(
    private val absences: AbsenceRepository,
    private val currentService: CurrentServiceSource,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<SickLeaveStats> =
        combine(absences.observeAll(), currentService.observe()) { list, profile ->
            SickLeaveCalculator.calculate(list, profile?.contract, LocalDate.now(clock))
        }
}
