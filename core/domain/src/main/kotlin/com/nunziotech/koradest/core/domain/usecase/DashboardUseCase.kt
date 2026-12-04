package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.CreditSchedule
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.MonthPicture
import com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.calc.SpendingStatisticsCalculator
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.CurrentService
import java.time.Clock
import java.time.LocalDateTime
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class Dashboard(
    val now: LocalDateTime,
    val userName: String,
    val service: CurrentService?,
    val sickLeave: SickLeaveStats,
    val credits: CreditSchedule,
    val month: MonthPicture,
    val budgetStarted: Boolean,
    val dueSoon: List<DueItem>,
    val currentPayslip: com.nunziotech.koradest.core.model.Payslip? = null,
    val currentPayslipDeltaCents: Long? = null,
    val previousPayslipMonth: YearMonth? = null,
)

class ObserveDashboardUseCase @Inject constructor(
    private val currentService: CurrentServiceSource,
    private val absences: AbsenceRepository,
    private val familyBudget: ObserveFamilyBudgetUseCase,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<Dashboard> = combine(
        currentService.observe(),
        absences.observeAll(),
        familyBudget(),
    ) { current, absenceList, data ->
        val now = LocalDateTime.now(clock)
        val today = now.toLocalDate()
        val currentMonth = YearMonth.from(today)
        val ledger = FamilyBudget.ledger(data.entries, data.noipa, data.archive, data.plan, today)
        val stats = SpendingStatisticsCalculator.analyze(ledger, currentMonth, today)
        val currentPayslip = data.noipa.payslips
            .filter { it.referenceMonth == currentMonth }
            .maxWithOrNull(compareBy({ it.producedOn }, { it.netCents }))
            ?: data.noipa.payslips.maxWithOrNull(compareBy({ it.referenceMonth }, { it.producedOn }))
        val previousPayslip = currentPayslip?.let {
            com.nunziotech.koradest.core.domain.calc.PayslipAnalyzer.previousOf(it, data.noipa.payslips)
        }
        Dashboard(
            now = now,
            userName = data.noipa.profile?.displayName.orEmpty(),
            service = current,
            sickLeave = SickLeaveCalculator.calculate(absenceList, current?.contract, today),
            credits = CreditSchedule.of(data.noipa, data.archive, today),
            month = FamilyBudget.picture(ledger, data.plan, currentMonth, today, stats.totalRecommendedReserveCents),
            budgetStarted = ledger.isNotEmpty() || data.plan != FamilyPlan(noipaIncome = data.plan.noipaIncome),
            dueSoon = FamilyBudget.dueItems(data.plan, today.plusDays(DueWindowDays))
                .filter { it.settleable || !it.date.isBefore(today) }
                .take(DueShown),
            currentPayslip = currentPayslip,
            currentPayslipDeltaCents = if (currentPayslip != null && previousPayslip != null) {
                currentPayslip.netCents - previousPayslip.netCents
            } else {
                null
            },
            previousPayslipMonth = previousPayslip?.referenceMonth,
        )
    }

    private companion object {
        const val DueWindowDays = 30L
        const val DueShown = 3
    }
}
