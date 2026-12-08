package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class LeaveSummary(
    val accruedVacationDays: Int,
    val usedVacationDays: Int,
    val remainingVacationDays: Int,
    val accruedFormerHolidays: Int,
    val usedFormerHolidays: Int,
    val remainingFormerHolidays: Int,
    val personalLeaveUsed: Int,
    val personalLeaveAllowance: Int,
    val law104MonthDays: Int,
    val law104MonthAllowance: Int,
    val brunettaDaysThisYear: Int,
    val monetizableLeavePossible: Boolean,
    val personalLeavePaid: Boolean = true,
    val contractType: ContractType? = null,
    val isArt70Leave: Boolean = false,
    val returnsToTenureOn: LocalDate? = null,
)

data class NaspiMonthProjection(
    val monthIndex: Int,
    val amountCents: Long,
    val decalageApplied: Boolean,
)

data class NaspiEstimate(
    val contractEnd: LocalDate,
    val daysUntilEnd: Long,
    val optimalDeadline: LocalDate,
    val finalDeadline: LocalDate,
    val contributedWeeks: Int,
    val estimatedDurationWeeks: Int,
    val estimatedMonthlyCents: Long?,
    val monthlySchedule: List<NaspiMonthProjection> = emptyList(),
)

object LeaveAndNaspiCalculator {

    private const val BaseVacationDays = 30
    private const val SeniorVacationDays = 32
    private const val FormerHolidayAllowance = 4
    private const val PaidPersonalLeaveLimit = 3
    private const val ShortSubUnpaidPersonalLeaveLimit = 6
    private const val Law104MonthlyLimit = 3
    private const val BrunettaPerEventCap = 10
    private const val CommercialYearDays = 360.0
    private const val NaspiOptimalDays = 8L
    private const val NaspiMaxDays = 68L
    private const val NaspiMaxWeeks = 104
    private const val DecalageStartMonthStandard = 6
    private const val DecalageStartMonthOver55 = 8
    private const val DecalagePercent = 3L

    private data class NaspiYearParams(val thresholdCents: Long, val capCents: Long)

    private val NaspiParamsByYear = mapOf(
        2024 to NaspiYearParams(thresholdCents = 142_521L, capCents = 155_042L),
        2025 to NaspiYearParams(thresholdCents = 143_661L, capCents = 156_282L),
        2026 to NaspiYearParams(thresholdCents = 143_661L, capCents = 156_282L),
    )

    private fun naspiParamsFor(year: Int): NaspiYearParams =
        NaspiParamsByYear[year] ?: NaspiParamsByYear.maxBy { it.key }.value

    fun schoolYearStart(today: LocalDate): LocalDate =
        LocalDate.of(if (today.monthValue >= 9) today.year else today.year - 1, 9, 1)

    fun leaveSummary(
        absences: List<Absence>,
        currentService: CurrentService?,
        archive: NoipaArchive,
        today: LocalDate,
    ): LeaveSummary {
        val syStart = schoolYearStart(today)
        val syEnd = LocalDate.of(syStart.year + 1, 8, 31)
        val contracts = SchoolRecords.contracts(archive.school)
        val totalHistoricalDays = contracts.sumOf {
            ChronoUnit.DAYS.between(it.start, minOf(it.end, today)).coerceAtLeast(0L) + 1L
        }
        val senior = currentService?.seniorVacationTier == true ||
            currentService?.contract == ContractType.PERMANENT ||
            totalHistoricalDays >= 3L * 365L
        val annualQuota = if (senior) SeniorVacationDays else BaseVacationDays

        val yearServiceDays = serviceDaysInWindow(syStart, syEnd, currentService, contracts)
        val ratio = (yearServiceDays.toDouble() / CommercialYearDays).coerceIn(0.0, 1.0)
        val accruedVacation = if (yearServiceDays == 0) 0 else (annualQuota * ratio).roundToInt().coerceAtMost(annualQuota)
        val accruedFormer = if (yearServiceDays == 0) 0 else (FormerHolidayAllowance * ratio).roundToInt().coerceAtMost(FormerHolidayAllowance)

        val yearAbsences = absences.filter { !it.endDate.isBefore(syStart) && !it.startDate.isAfter(syEnd) }
        val usedVacation = yearAbsences.filter { it.category == AbsenceCategory.ANNUAL_LEAVE }.sumOf { it.days }
        val usedFormer = yearAbsences.filter { it.category == AbsenceCategory.FORMER_HOLIDAYS }.sumOf { it.days }
        val personalUsed = yearAbsences.filter { it.category == AbsenceCategory.PERSONAL_LEAVE }.sumOf { it.days }
        val currentMonth = YearMonth.from(today)
        val law104Month = absences
            .filter {
                it.category == AbsenceCategory.LAW_104 &&
                    !it.endDate.isBefore(currentMonth.atDay(1)) &&
                    !it.startDate.isAfter(currentMonth.atEndOfMonth())
            }
            .sumOf { it.days }
        val brunettaDays = yearAbsences
            .filter { it.category == AbsenceCategory.SICK_LEAVE }
            .sumOf { minOf(it.days, BrunettaPerEventCap) }

        val contract = currentService?.contract
        val isShortSub = contract == ContractType.SHORT_SUBSTITUTION
        val isArt70 = currentService?.isArt70Leave == true
        val personalLimit = if (isShortSub) ShortSubUnpaidPersonalLeaveLimit else PaidPersonalLeaveLimit
        val personalPaid = !isShortSub
        // Ex art. 59 / art. 70: al termine della supplenza al 30/06 il dipendente di ruolo non cessa il
        // rapporto ma rientra sulla sede di titolarità, quindi le ferie residue si fruiscono e non si monetizzano.
        val monetizable = !isArt70 && contract in setOf(
            ContractType.FIXED_TERM_UNTIL_30_JUNE,
            ContractType.SHORT_SUBSTITUTION,
        )

        return LeaveSummary(
            accruedVacationDays = accruedVacation,
            usedVacationDays = usedVacation,
            remainingVacationDays = (accruedVacation - usedVacation).coerceAtLeast(0),
            accruedFormerHolidays = accruedFormer,
            usedFormerHolidays = usedFormer,
            remainingFormerHolidays = (accruedFormer - usedFormer).coerceAtLeast(0),
            personalLeaveUsed = personalUsed,
            personalLeaveAllowance = personalLimit,
            law104MonthDays = law104Month,
            law104MonthAllowance = Law104MonthlyLimit,
            brunettaDaysThisYear = brunettaDays,
            monetizableLeavePossible = monetizable,
            personalLeavePaid = personalPaid,
            contractType = contract,
            isArt70Leave = isArt70,
            returnsToTenureOn = currentService?.returnsToTenureOn,
        )
    }

    fun naspiEstimate(
        currentService: CurrentService?,
        archive: NoipaArchive,
        snapshot: NoipaSnapshot,
        today: LocalDate,
    ): NaspiEstimate? {
        if (currentService?.isArt70Leave == true || currentService?.contract == ContractType.PERMANENT) {
            return null
        }
        val contractEnd = currentService?.end
            ?: SchoolRecords.contracts(archive.school)
                .filter { !it.end.isBefore(today.minusDays(NaspiMaxDays)) && !it.kind.contains("indeterminato", ignoreCase = true) }
                .maxByOrNull { it.end }
                ?.end
            ?: return null

        val daysUntil = ChronoUnit.DAYS.between(today, contractEnd)
        if (daysUntil < -NaspiMaxDays) return null

        val windowStart = contractEnd.minusYears(4)
        val contracts = SchoolRecords.contracts(archive.school)
        val contributedDays = if (contracts.isNotEmpty()) {
            contracts.sumOf { contract ->
                val from = maxOf(contract.start, windowStart)
                val to = minOf(contract.end, contractEnd)
                if (to.isBefore(from)) 0L else ChronoUnit.DAYS.between(from, to) + 1L
            }
        } else if (currentService != null) {
            val from = maxOf(currentService.start, windowStart)
            if (contractEnd.isBefore(from)) 0L else ChronoUnit.DAYS.between(from, contractEnd) + 1L
        } else {
            0L
        }

        val contributedWeeks = (contributedDays / 7L).toInt().coerceAtLeast(0)
        val durationWeeks = (contributedWeeks / 2).coerceIn(0, NaspiMaxWeeks)
        val recentPayslips = snapshot.payslips.filter { it.grossCents > 0L || it.netCents > 0L }.take(12)
        val avgMonthlyGrossCents = recentPayslips
            .map { if (it.grossCents > 0L) it.grossCents else (it.netCents * 128L) / 100L }
            .takeIf { it.isNotEmpty() }
            ?.average()
            ?.toLong()

        val params = naspiParamsFor(contractEnd.year)
        val estimatedMonthly = avgMonthlyGrossCents?.let { base ->
            val raw = if (base <= params.thresholdCents) {
                (base * 75L) / 100L
            } else {
                (params.thresholdCents * 75L) / 100L + ((base - params.thresholdCents) * 25L) / 100L
            }
            raw.coerceAtMost(params.capCents)
        }
        val schedule = estimatedMonthly?.let { initial ->
            buildDecalageSchedule(initial, durationWeeks, over55 = false)
        }.orEmpty()

        return NaspiEstimate(
            contractEnd = contractEnd,
            daysUntilEnd = daysUntil,
            optimalDeadline = contractEnd.plusDays(NaspiOptimalDays),
            finalDeadline = contractEnd.plusDays(NaspiMaxDays),
            contributedWeeks = contributedWeeks,
            estimatedDurationWeeks = durationWeeks,
            estimatedMonthlyCents = estimatedMonthly,
            monthlySchedule = schedule,
        )
    }

    fun buildDecalageSchedule(
        initialMonthlyCents: Long,
        durationWeeks: Int,
        over55: Boolean = false,
    ): List<NaspiMonthProjection> {
        val months = ((durationWeeks + 3) / 4).coerceIn(0, 24)
        if (months == 0 || initialMonthlyCents <= 0L) return emptyList()
        val startMonth = if (over55) DecalageStartMonthOver55 else DecalageStartMonthStandard
        var current = initialMonthlyCents
        return (1..months).map { month ->
            val apply = month >= startMonth
            if (apply) {
                current = (current * (100L - DecalagePercent)) / 100L
            }
            NaspiMonthProjection(monthIndex = month, amountCents = current, decalageApplied = apply)
        }
    }

    private fun serviceDaysInWindow(
        start: LocalDate,
        end: LocalDate,
        currentService: CurrentService?,
        contracts: List<SchoolContract>,
    ): Int {
        val intervals = buildList {
            contracts.forEach { add(it.start to it.end) }
            if (currentService != null) {
                add(currentService.start to currentService.end)
            }
        }.mapNotNull { (from, to) ->
            val clampedFrom = maxOf(from, start)
            val clampedTo = minOf(to, end)
            if (clampedTo.isBefore(clampedFrom)) null else clampedFrom to clampedTo
        }.sortedBy { it.first }
        if (intervals.isEmpty()) return 0
        val merged = mutableListOf(intervals.first())
        for (i in 1 until intervals.size) {
            val next = intervals[i]
            val last = merged.last()
            if (!next.first.isAfter(last.second.plusDays(1))) {
                merged[merged.lastIndex] = last.first to maxOf(last.second, next.second)
            } else {
                merged.add(next)
            }
        }
        return merged.sumOf { (from, to) -> (ChronoUnit.DAYS.between(from, to) + 1L).toInt() }
    }
}
