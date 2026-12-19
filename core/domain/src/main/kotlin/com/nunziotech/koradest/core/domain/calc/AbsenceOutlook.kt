package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import java.time.LocalDate
import java.time.YearMonth

enum class AbsenceAlertKind {
    SICK_FULL_PAY_LEFT,
    SICK_NEXT_TIER,
    SICK_REDUCED_PAY,
    SICK_UNPAID,
    SICK_NEAR_CEILING,
    SICK_CEILING_REACHED,
    SICK_SHORT_NEAR_CEILING,
    SICK_COST_THIS_YEAR,
    PARENTAL_REDUCED_PAY,
    PARENTAL_NEAR_LIMIT,
    LAW_104_MONTH_EXCEEDED,
    UNPAID_LEAVE_COST,
}

enum class AbsenceAlertSeverity { INFO, WARNING, CRITICAL }

data class AbsenceAlert(
    val kind: AbsenceAlertKind,
    val severity: AbsenceAlertSeverity,
    val days: Int = 0,
    val percent: Int = 0,
    val amountCents: Long = 0L,
)

data class AbsenceOutlook(
    val alerts: List<AbsenceAlert>,
    val monthlyDeductionCents: Long,
)

object AbsenceOutlookBuilder {
    private const val NearTierDays = 30
    private const val NearCeilingDays = 60
    private const val ParentalCeilingDays = 180
    private const val ParentalNearDays = 150
    private const val Law104MonthlyDays = 3
    private const val ParentalUnpaidShare = 70L
    private const val MonthsInSchoolYear = 10L
    private const val ShortCeilingMargin = 7
    private const val FixedTermNearTierDays = 10

    fun build(
        absences: List<Absence>,
        stats: SickLeaveStats,
        impact: AbsenceFinancialImpact,
        today: LocalDate,
    ): AbsenceOutlook {
        val alerts = buildList {
            addAll(sickAlerts(stats))
            if (impact.sickTierDeductionCents > 0L) {
                add(AbsenceAlert(AbsenceAlertKind.SICK_COST_THIS_YEAR, AbsenceAlertSeverity.WARNING, amountCents = impact.sickTierDeductionCents))
            }
            addAll(parentalAlerts(absences, impact.estimatedDailyNetCents, today))
            addAll(law104Alerts(absences))
            if (impact.unpaidLeaveDeductionCents > 0L) {
                add(AbsenceAlert(AbsenceAlertKind.UNPAID_LEAVE_COST, AbsenceAlertSeverity.WARNING, amountCents = impact.unpaidLeaveDeductionCents))
            }
        }
        val monthly = impact.totalEstimatedDeductionCents.coerceAtLeast(0L) / MonthsInSchoolYear
        return AbsenceOutlook(alerts.sortedByDescending { it.severity.ordinal }, monthly)
    }

    private fun sickAlerts(stats: SickLeaveStats): List<AbsenceAlert> = when (stats.regime) {
        SickLeaveRegime.PERMANENT -> permanentAlerts(stats)
        SickLeaveRegime.FIXED_TERM -> fixedTermAlerts(stats)
        SickLeaveRegime.SHORT_SUBSTITUTION ->
            if (stats.daysInWindow >= stats.ceilingDays - ShortCeilingMargin) {
                listOf(AbsenceAlert(AbsenceAlertKind.SICK_SHORT_NEAR_CEILING, AbsenceAlertSeverity.CRITICAL, days = stats.daysRemaining))
            } else {
                emptyList()
            }
        SickLeaveRegime.UNKNOWN -> emptyList()
    }

    private fun permanentAlerts(stats: SickLeaveStats): List<AbsenceAlert> {
        val used = stats.daysInWindow
        val ceiling = SickLeaveCalculator.CeilingDays
        val ninetyStart = SickLeaveCalculator.FullPayDays
        val fiftyStart = ninetyStart + SickLeaveCalculator.NinetyPercentDays
        return buildList {
            when {
                used >= ceiling -> add(AbsenceAlert(AbsenceAlertKind.SICK_CEILING_REACHED, AbsenceAlertSeverity.CRITICAL, days = used - ceiling))
                used >= fiftyStart -> add(AbsenceAlert(AbsenceAlertKind.SICK_REDUCED_PAY, AbsenceAlertSeverity.CRITICAL, days = ceiling - used, percent = 50))
                used >= ninetyStart -> add(AbsenceAlert(AbsenceAlertKind.SICK_REDUCED_PAY, AbsenceAlertSeverity.WARNING, days = fiftyStart - used, percent = 90))
                else -> {
                    add(AbsenceAlert(AbsenceAlertKind.SICK_FULL_PAY_LEFT, AbsenceAlertSeverity.INFO, days = ninetyStart - used))
                    if (ninetyStart - used <= NearTierDays) {
                        add(AbsenceAlert(AbsenceAlertKind.SICK_NEXT_TIER, AbsenceAlertSeverity.WARNING, days = ninetyStart - used, percent = 90))
                    }
                }
            }
            if (used < ceiling && ceiling - used <= NearCeilingDays) {
                add(AbsenceAlert(AbsenceAlertKind.SICK_NEAR_CEILING, AbsenceAlertSeverity.CRITICAL, days = ceiling - used))
            }
        }
    }

    private fun fixedTermAlerts(stats: SickLeaveStats): List<AbsenceAlert> = buildList {
        val yearDays = stats.daysInCurrentSchoolYear
        val fullLimit = SickLeaveCalculator.FixedTermFullPayYearDays
        val fiftyLimit = SickLeaveCalculator.FixedTermFiftyPercentYearDays
        when {
            stats.daysUnpaid > 0 -> add(AbsenceAlert(AbsenceAlertKind.SICK_UNPAID, AbsenceAlertSeverity.CRITICAL, days = stats.daysUnpaid))
            yearDays >= fullLimit -> add(
                AbsenceAlert(
                    AbsenceAlertKind.SICK_REDUCED_PAY,
                    AbsenceAlertSeverity.WARNING,
                    days = (fullLimit + fiftyLimit - yearDays).coerceAtLeast(0),
                    percent = 50,
                ),
            )
            else -> {
                val left = fullLimit - yearDays
                add(AbsenceAlert(AbsenceAlertKind.SICK_FULL_PAY_LEFT, AbsenceAlertSeverity.INFO, days = left))
                if (left <= FixedTermNearTierDays) {
                    add(AbsenceAlert(AbsenceAlertKind.SICK_NEXT_TIER, AbsenceAlertSeverity.WARNING, days = left, percent = 50))
                }
            }
        }
        if (stats.daysRemaining <= NearTierDays) {
            add(AbsenceAlert(AbsenceAlertKind.SICK_NEAR_CEILING, AbsenceAlertSeverity.CRITICAL, days = stats.daysRemaining))
        }
    }

    private fun parentalAlerts(absences: List<Absence>, dailyNetCents: Long, today: LocalDate): List<AbsenceAlert> {
        val total = absences
            .filter { it.category == AbsenceCategory.PARENTAL_LEAVE && !it.startDate.isAfter(today.plusYears(1)) }
            .sumOf { it.days }
        if (total == 0) return emptyList()
        val cost = total.toLong() * dailyNetCents * ParentalUnpaidShare / 100L
        return buildList {
            add(AbsenceAlert(AbsenceAlertKind.PARENTAL_REDUCED_PAY, AbsenceAlertSeverity.WARNING, days = total, percent = 30, amountCents = cost))
            if (total >= ParentalNearDays) {
                add(AbsenceAlert(AbsenceAlertKind.PARENTAL_NEAR_LIMIT, AbsenceAlertSeverity.CRITICAL, days = (ParentalCeilingDays - total).coerceAtLeast(0)))
            }
        }
    }

    private fun law104Alerts(absences: List<Absence>): List<AbsenceAlert> {
        val perMonth = mutableMapOf<YearMonth, Int>()
        absences.filter { it.category == AbsenceCategory.LAW_104 }.forEach { absence ->
            var day = absence.startDate
            while (!day.isAfter(absence.endDate)) {
                perMonth.merge(YearMonth.from(day), 1, Int::plus)
                day = day.plusDays(1)
            }
        }
        val worst = perMonth.values.maxOrNull() ?: return emptyList()
        return if (worst > Law104MonthlyDays) {
            listOf(AbsenceAlert(AbsenceAlertKind.LAW_104_MONTH_EXCEEDED, AbsenceAlertSeverity.WARNING, days = worst - Law104MonthlyDays))
        } else {
            emptyList()
        }
    }
}
