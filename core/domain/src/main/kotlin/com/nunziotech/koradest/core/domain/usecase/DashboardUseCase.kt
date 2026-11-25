package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.BudgetCalculator
import com.nunziotech.koradest.core.domain.calc.BudgetSummary
import com.nunziotech.koradest.core.domain.calc.ServiceCalculator
import com.nunziotech.koradest.core.domain.calc.ServiceStats
import com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SchoolRepository
import com.nunziotech.koradest.core.model.SalaryConfig
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class Dashboard(
    val school: SchoolProfile?,
    val service: ServiceStats?,
    val sickLeave: SickLeaveStats,
    val budget: BudgetSummary,
    val salaryConfig: SalaryConfig?,
    val nextPayment: UpcomingPayment?,
    val absenceCount: Int,
    val entryCount: Int,
)

class ObserveDashboardUseCase @Inject constructor(
    private val school: SchoolRepository,
    private val absences: AbsenceRepository,
    private val budget: BudgetRepository,
    private val noipa: NoipaRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<Dashboard> = combine(
        school.observe(),
        absences.observeAll(),
        budget.observeEntries(),
        budget.observeSalaryConfig(),
        noipa.observeSnapshot(),
    ) { profile, absenceList, entries, config, snapshot ->
        val today = LocalDate.now(clock)
        Dashboard(
            school = profile,
            service = profile?.let { ServiceCalculator.calculate(it, today) },
            sickLeave = SickLeaveCalculator.calculate(absenceList, profile?.contractType, today),
            budget = BudgetCalculator.summarize(entries),
            salaryConfig = config,
            nextPayment = snapshot.upcomingPayments
                .filter { it.payableOn != null && !it.payableOn!!.isBefore(today) }
                .minByOrNull { it.payableOn!! },
            absenceCount = absenceList.size,
            entryCount = entries.size,
        )
    }
}
