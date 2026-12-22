package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.calc.AbsenceFinancialImpactCalculator
import com.nunziotech.koradest.core.domain.calc.AbsenceOutlookBuilder
import com.nunziotech.koradest.core.domain.calc.CreditSchedule
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.MonthPicture
import com.nunziotech.koradest.core.domain.calc.NextPaymentForecast
import com.nunziotech.koradest.core.domain.calc.NextPaymentForecaster
import com.nunziotech.koradest.core.domain.calc.SickLeaveCalculator
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.calc.SpendingStatisticsCalculator
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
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
    val currentMonthPayslips: List<com.nunziotech.koradest.core.model.Payslip> = emptyList(),
    val currentMonthTotalNetCents: Long? = currentPayslip?.netCents,
    val currentMonthNoticesCount: Int = 0,
    val currentPayslipDeltaCents: Long? = null,
    val previousPayslipMonth: YearMonth? = null,
    val nextPaymentForecast: NextPaymentForecast? = null,
)

class ObserveDashboardUseCase @Inject constructor(
    private val currentService: CurrentServiceSource,
    private val absences: AbsenceRepository,
    private val familyBudget: ObserveFamilyBudgetUseCase,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<Dashboard> = combine(
        currentService.observe(),
        absences.observeAll(),
        familyBudget(),
        settings.observe(),
    ) { current, absenceList, data, preferences ->
        val now = LocalDateTime.now(clock)
        val today = now.toLocalDate()
        val currentMonth = YearMonth.from(today)
        val ledger = FamilyBudget.ledger(data.entries, data.noipa, data.archive, data.plan, today)
        val monthDue = FamilyBudget.dueItems(data.plan, currentMonth.atEndOfMonth())
        val stats = SpendingStatisticsCalculator.analyze(ledger, currentMonth, today, monthDue)
        val displayMonth = if (data.noipa.payslips.any { it.referenceMonth == currentMonth }) {
            currentMonth
        } else {
            data.noipa.payslips.maxOfOrNull { it.referenceMonth }
        }
        val monthPayslips = displayMonth?.let { target ->
            data.noipa.payslips
                .filter { it.referenceMonth == target }
                .sortedWith(compareByDescending<com.nunziotech.koradest.core.model.Payslip> { it.payableOn }
                    .thenByDescending { it.producedOn }
                    .thenByDescending { it.netCents })
        }.orEmpty()
        val currentPayslip = monthPayslips.firstOrNull()
        val currentTotalCents = monthPayslips.takeIf { it.isNotEmpty() }?.sumOf { it.netCents }
        val previousMonth = displayMonth?.let { target ->
            data.noipa.payslips
                .map { it.referenceMonth }
                .filter { it.isBefore(target) }
                .maxOrNull()
        }
        val previousTotalCents = previousMonth?.let { prev ->
            data.noipa.payslips.filter { it.referenceMonth == prev }.sumOf { it.netCents }
        }
        val noticesCount = displayMonth?.let { target ->
            val ymPrefix = "%04d%02d".format(target.year, target.monthValue)
            data.archive.payments
                .filter { payment ->
                    payment.reference.installment.startsWith(ymPrefix) ||
                        payment.payableOn?.let(YearMonth::from) == target
                }
                .sumOf { payment ->
                    payment.reductions.size +
                        (if (payment.cancelled || payment.reversalDate.isNotBlank()) 1 else 0)
                }
        } ?: 0
        val absenceStats = SickLeaveCalculator.calculate(absenceList, current?.contract, today)
        val absenceImpact = AbsenceFinancialImpactCalculator.evaluate(absenceList, current, data.archive, data.noipa, today)
        val absenceDeduction = AbsenceOutlookBuilder.build(absenceList, absenceStats, absenceImpact, today).monthlyDeductionCents
        val forecast = NextPaymentForecaster.forecast(data.noipa.payslips, today, absenceDeduction)
        val picture = FamilyBudget.picture(ledger, data.plan, currentMonth, today, stats.totalRecommendedReserveCents)
        val probableIncome = forecast
            ?.takeIf { it.month == currentMonth && picture.expectedCents == 0L }
            ?.let { it.expectedNetCents * it.probabilityPercent / PercentBase }
            ?: 0L
        Dashboard(
            now = now,
            userName = data.noipa.profile?.displayName.orEmpty(),
            service = current,
            sickLeave = absenceStats,
            credits = CreditSchedule.of(data.noipa, data.archive, today, preferences.ignoredPendingKeys),
            month = picture.copy(probableIncomeCents = probableIncome),
            budgetStarted = ledger.isNotEmpty() || data.plan != FamilyPlan(noipaIncome = data.plan.noipaIncome),
            dueSoon = FamilyBudget.dueItems(data.plan, today.plusDays(DueWindowDays))
                .filter { it.settleable || !it.date.isBefore(today) }
                .take(DueShown),
            currentPayslip = currentPayslip,
            currentMonthPayslips = monthPayslips,
            currentMonthTotalNetCents = currentTotalCents,
            currentMonthNoticesCount = noticesCount,
            currentPayslipDeltaCents = if (currentTotalCents != null && previousTotalCents != null) {
                currentTotalCents - previousTotalCents
            } else {
                null
            },
            previousPayslipMonth = previousMonth,
            nextPaymentForecast = forecast,
        )
    }

    private companion object {
        const val DueWindowDays = 30L
        const val DueShown = 3
        const val PercentBase = 100L
    }
}
