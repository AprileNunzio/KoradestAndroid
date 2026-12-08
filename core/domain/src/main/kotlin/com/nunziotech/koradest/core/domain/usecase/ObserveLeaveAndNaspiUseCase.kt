package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.AbsenceFinancialImpact
import com.nunziotech.koradest.core.domain.calc.AbsenceFinancialImpactCalculator
import com.nunziotech.koradest.core.domain.calc.LeaveAndNaspiCalculator
import com.nunziotech.koradest.core.domain.calc.LeaveSummary
import com.nunziotech.koradest.core.domain.calc.NaspiEstimate
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class LeaveAndNaspiOverview(
    val leave: LeaveSummary,
    val naspi: NaspiEstimate?,
    val financialImpact: AbsenceFinancialImpact? = null,
)

class ObserveLeaveAndNaspiUseCase @Inject constructor(
    private val absences: AbsenceRepository,
    private val service: CurrentServiceSource,
    private val noipa: NoipaRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<LeaveAndNaspiOverview> = combine(
        absences.observeAll(),
        service.observe(),
        noipa.observeArchive(),
        noipa.observeSnapshot(),
    ) { list, current, archive, snapshot ->
        val today = LocalDate.now(clock)
        LeaveAndNaspiOverview(
            leave = LeaveAndNaspiCalculator.leaveSummary(list, current, archive, today),
            naspi = LeaveAndNaspiCalculator.naspiEstimate(current, archive, snapshot, today),
            financialImpact = AbsenceFinancialImpactCalculator.evaluate(list, current, archive, snapshot, today),
        )
    }
}
