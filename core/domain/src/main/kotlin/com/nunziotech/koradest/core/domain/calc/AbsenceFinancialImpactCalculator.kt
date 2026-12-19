package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.StaffCategory
import java.time.LocalDate

enum class SummerFinancialOutcome {
    CONTINUOUS_SALARY,

    RETURN_TO_TENURE,

    CONTRACT_END_NASPI_AND_LEAVE,
}

data class AbsenceFinancialImpact(
    val estimatedDailyNetCents: Long,
    val brunettaDeductionCents: Long,
    val sickTierDeductionCents: Long,
    val unpaidLeaveDeductionCents: Long,
    val totalEstimatedDeductionCents: Long,
    val estimatedMonetizableLeaveCents: Long,
    val summerOutcome: SummerFinancialOutcome,
    val returnsToTenureOn: LocalDate?,
    val seniorityInterruptedDays: Int,
)

object AbsenceFinancialImpactCalculator {

    private const val DaysPerSalaryMonth = 30L
    private const val DefaultBrunettaAtaDailyCents = 450L
    private const val DefaultBrunettaTeacherDailyCents = 750L

    private val AccessoryKeywords = listOf("retribuzione prof", "r.p.d.", "compenso indiv", "c.i.a.", "indennita di direzione", "indennità di direzione")

    private fun accessoryDailyCents(snapshot: NoipaSnapshot): Long? {
        val latest = snapshot.payslips
            .filter { it.earnings.isNotEmpty() }
            .maxByOrNull { it.referenceMonth }
            ?: return null
        val accessory = latest.earnings
            .filter { line -> line.amountCents > 0L && AccessoryKeywords.any { it in line.description.lowercase() } }
            .sumOf { it.amountCents }
        return if (accessory > 0L) accessory / DaysPerSalaryMonth else null
    }

    fun evaluate(
        absences: List<Absence>,
        currentService: CurrentService?,
        archive: NoipaArchive,
        snapshot: NoipaSnapshot,
        today: LocalDate,
    ): AbsenceFinancialImpact {
        val avgMonthlyNetCents = snapshot.payslips
            .filter { it.netCents > 0L }
            .take(6)
            .map { it.netCents }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toLong()
            ?: 0L
        val dailyNet = avgMonthlyNetCents / DaysPerSalaryMonth

        val leave = LeaveAndNaspiCalculator.leaveSummary(absences, currentService, archive, today)
        val sick = SickLeaveCalculator.calculate(absences, currentService?.contract, today)

        val fallbackBrunettaDaily = if (currentService?.staffCategory == StaffCategory.TEACHER) {
            DefaultBrunettaTeacherDailyCents
        } else {
            DefaultBrunettaAtaDailyCents
        }
        val brunettaDaily = accessoryDailyCents(snapshot) ?: fallbackBrunettaDaily
        val brunettaCents = leave.brunettaDaysThisYear.toLong() * brunettaDaily

        val sickTierCents = when (sick.regime) {
            SickLeaveRegime.SHORT_SUBSTITUTION -> (sick.daysAtFiftyPercent.toLong() * dailyNet) / 2L
            SickLeaveRegime.FIXED_TERM -> (sick.daysAtFiftyPercent.toLong() * dailyNet) / 2L +
                sick.daysUnpaid.toLong() * dailyNet
            SickLeaveRegime.PERMANENT -> {
                val (ninety, fifty) = SickLeaveCalculator.currentYearTierDays(absences, today)
                (ninety.toLong() * dailyNet) / 10L + (fifty.toLong() * dailyNet) / 2L
            }
            SickLeaveRegime.UNKNOWN -> 0L
        }

        val syStart = SickLeaveCalculator.schoolYearStart(today)
        val syEnd = LocalDate.of(syStart.year + 1, 8, 31)
        val yearAbsences = absences.filter { !it.endDate.isBefore(syStart) && !it.startDate.isAfter(syEnd) }
        val unpaidDays = yearAbsences
            .filter { absence ->
                absence.category == AbsenceCategory.UNPAID_LEAVE ||
                    (absence.category == AbsenceCategory.PERSONAL_LEAVE && currentService?.contract == ContractType.SHORT_SUBSTITUTION)
            }
            .sumOf { it.days }
        val unpaidCents = unpaidDays.toLong() * dailyNet

        val summerOutcome = when {
            currentService?.isArt70Leave == true -> SummerFinancialOutcome.RETURN_TO_TENURE
            currentService?.contract == ContractType.PERMANENT ||
                currentService?.contract == ContractType.FIXED_TERM_UNTIL_31_AUGUST ->
                SummerFinancialOutcome.CONTINUOUS_SALARY
            else -> SummerFinancialOutcome.CONTRACT_END_NASPI_AND_LEAVE
        }

        val monetizableLeaveCents = if (leave.monetizableLeavePossible && dailyNet > 0L) {
            leave.remainingVacationDays.toLong() * dailyNet
        } else {
            0L
        }

        val seniorityInterrupted = unpaidDays + sick.daysUnpaid

        return AbsenceFinancialImpact(
            estimatedDailyNetCents = dailyNet,
            brunettaDeductionCents = brunettaCents,
            sickTierDeductionCents = sickTierCents,
            unpaidLeaveDeductionCents = unpaidCents,
            totalEstimatedDeductionCents = brunettaCents + sickTierCents + unpaidCents,
            estimatedMonetizableLeaveCents = monetizableLeaveCents,
            summerOutcome = summerOutcome,
            returnsToTenureOn = currentService?.returnsToTenureOn,
            seniorityInterruptedDays = seniorityInterrupted,
        )
    }
}
