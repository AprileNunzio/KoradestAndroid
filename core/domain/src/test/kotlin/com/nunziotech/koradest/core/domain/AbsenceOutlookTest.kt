package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.AbsenceAlertKind
import com.nunziotech.koradest.core.domain.calc.AbsenceAlertSeverity
import com.nunziotech.koradest.core.domain.calc.AbsenceFinancialImpact
import com.nunziotech.koradest.core.domain.calc.AbsenceOutlookBuilder
import com.nunziotech.koradest.core.domain.calc.SickLeaveRegime
import com.nunziotech.koradest.core.domain.calc.SickLeaveStats
import com.nunziotech.koradest.core.domain.calc.SummerFinancialOutcome
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Test

class AbsenceOutlookTest {
    private val today = LocalDate.of(2026, 12, 1)

    private fun impact(sick: Long = 0L, total: Long = sick) = AbsenceFinancialImpact(
        estimatedDailyNetCents = 5_000L,
        brunettaDeductionCents = 0L,
        sickTierDeductionCents = sick,
        unpaidLeaveDeductionCents = 0L,
        totalEstimatedDeductionCents = total,
        estimatedMonetizableLeaveCents = 0L,
        summerOutcome = SummerFinancialOutcome.CONTINUOUS_SALARY,
        returnsToTenureOn = null,
        seniorityInterruptedDays = 0,
    )

    private fun permanent(days: Int) = SickLeaveStats(
        daysInWindow = days,
        daysAtFullPay = days.coerceAtMost(270),
        daysAtNinetyPercent = 0,
        daysAtFiftyPercent = 0,
        daysRemaining = (540 - days).coerceAtLeast(0),
        progress = 0f,
        tiersApplicable = true,
        regime = SickLeaveRegime.PERMANENT,
    )

    @Test
    fun permanentNearCeilingIsCritical() {
        val outlook = AbsenceOutlookBuilder.build(emptyList(), permanent(500), impact(), today)
        assertTrue(outlook.alerts.any { it.kind == AbsenceAlertKind.SICK_NEAR_CEILING && it.days == 40 })
        assertTrue(outlook.alerts.first().severity == AbsenceAlertSeverity.CRITICAL)
    }

    @Test
    fun permanentReachedCeilingWarnsAboutTermination() {
        val outlook = AbsenceOutlookBuilder.build(emptyList(), permanent(545), impact(), today)
        assertTrue(outlook.alerts.any { it.kind == AbsenceAlertKind.SICK_CEILING_REACHED })
    }

    @Test
    fun law104OverThreeDaysInMonthRaisesAlert() {
        val absence = Absence("a", AbsenceCategory.LAW_104, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 6), "", "")
        val outlook = AbsenceOutlookBuilder.build(listOf(absence), permanent(10), impact(), today)
        assertTrue(outlook.alerts.any { it.kind == AbsenceAlertKind.LAW_104_MONTH_EXCEEDED && it.days == 2 })
    }
}
