package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.ContractEntitlementsCalculator
import com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
import com.nunziotech.koradest.core.domain.calc.compliance.AbsenceComplianceChecker
import com.nunziotech.koradest.core.domain.calc.compliance.ServiceCoverage
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.model.ComplianceIssue
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.StaffCategory
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Stato contrattuale usato dalla sezione Assenze per abilitare l'inserimento e segnalare anomalie. */
data class AbsenceCompliance(
    val inService: Boolean,
    val current: CurrentService?,
    val issues: List<ComplianceIssue>,
)

class ObserveAbsenceComplianceUseCase @Inject constructor(
    private val absences: AbsenceRepository,
    private val service: CurrentServiceSource,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<AbsenceCompliance> = combine(
        absences.observeAll(),
        service.observe(),
        service.observeServiceIntervals(),
    ) { list, current, intervals ->
        val today = LocalDate.now(clock)
        val inService = ServiceCoverage.isInService(current, today)
        val entitlements = if (inService) {
            ContractEntitlementsCalculator.evaluate(
                contractType = current?.contract,
                staffCategory = current?.staffCategory ?: StaffCategory.ATA,
                hasChildren = false,
                seniorVacationTier = current?.seniorVacationTier == true,
                absences = list,
                today = today,
                contractDaysInSchoolYear = ServiceCoverage.contractDaysInSchoolYear(current, today, intervals),
            )
        } else {
            null
        }
        AbsenceCompliance(
            inService = inService,
            current = current,
            issues = AbsenceComplianceChecker.check(
                absences = list,
                current = current,
                serviceIntervals = intervals,
                entitlements = entitlements,
                sickLeave = SickLeaveCalculator.calculate(list, current?.contract, today),
                today = today,
            ),
        )
    }
}
