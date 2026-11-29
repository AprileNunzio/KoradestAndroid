package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.CreditSchedule
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.MonthPicture
import com.nunziotech.koradest.core.domain.calc.ServiceCalculator
import com.nunziotech.koradest.core.domain.calc.ServiceStats
import com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.SchoolRepository
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.SchoolProfile
import java.time.Clock
import java.time.LocalDateTime
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class Dashboard(
    val now: LocalDateTime,
    val userName: String,
    val school: SchoolProfile?,
    val service: ServiceStats?,
    val sickLeave: SickLeaveStats,
    val credits: CreditSchedule,
    val month: MonthPicture,
    val budgetStarted: Boolean,
    val dueSoon: List<DueItem>,
)

class ObserveDashboardUseCase @Inject constructor(
    private val school: SchoolRepository,
    private val absences: AbsenceRepository,
    private val familyBudget: ObserveFamilyBudgetUseCase,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<Dashboard> = combine(
        school.observe(),
        absences.observeAll(),
        familyBudget(),
    ) { profile, absenceList, data ->
        val now = LocalDateTime.now(clock)
        val today = now.toLocalDate()
        val ledger = FamilyBudget.ledger(data.entries, data.noipa, data.archive, data.plan, today)
        Dashboard(
            now = now,
            userName = data.noipa.profile?.displayName.orEmpty(),
            school = profile,
            service = profile?.let { ServiceCalculator.calculate(it, today) },
            sickLeave = SickLeaveCalculator.calculate(absenceList, profile?.contractType, today),
            credits = CreditSchedule.of(data.noipa, data.archive, today),
            month = FamilyBudget.picture(ledger, data.plan, YearMonth.from(today), today),
            budgetStarted = ledger.isNotEmpty() || data.plan != FamilyPlan(noipaIncome = data.plan.noipaIncome),
            dueSoon = FamilyBudget.dueItems(data.plan, today.plusDays(DueWindowDays))
                .filter { it.settleable || !it.date.isBefore(today) }
                .take(DueShown),
        )
    }

    private companion object {
        const val DueWindowDays = 30L
        const val DueShown = 3
    }
}
