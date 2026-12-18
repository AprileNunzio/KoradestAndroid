package com.nunziotech.koradest.module.scoring.legalstatus

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CareerEngine
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.ThirdBandEngine
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class ResolvedLegalStatus(
    val activePeriod: ServicePeriod,
    val effectiveContract: ContractType,
    val staffCategory: StaffCategory,
    val activeRole: AtaProfile?,
    val isArt70Leave: Boolean,
    val keptTenurePeriod: ServicePeriod?,
    val returnsToTenureOn: LocalDate?,
    val seniorVacationTier: Boolean,
    val daysThisSchoolYear: Int,
) {
    fun toCurrentService(): CurrentService = CurrentService(
        schoolName = activePeriod.schoolName,
        schoolCode = activePeriod.schoolCode,
        start = activePeriod.start,
        end = activePeriod.end,
        contract = effectiveContract,
        daysThisYear = daysThisSchoolYear,
        staffCategory = staffCategory,
        isArt70Leave = isArt70Leave,
        keptTenureSchoolName = keptTenurePeriod?.schoolName.orEmpty(),
        returnsToTenureOn = returnsToTenureOn,
        seniorVacationTier = seniorVacationTier,
    )
}

object LegalStatusResolver {

    private const val ValidYearDays = 180
    private const val SeniorYearsThreshold = 3
    private const val SeniorCommercialDaysThreshold = 3 * 360

    fun inferContractType(period: ServicePeriod): ContractType {
        period.contract?.let { return it }
        val duration = ChronoUnit.DAYS.between(period.start, period.end) + 1
        return when {
            period.end.monthValue == 8 && period.end.dayOfMonth == 31 && duration >= 180 ->
                ContractType.FIXED_TERM_UNTIL_31_AUGUST
            period.end.monthValue == 6 && period.end.dayOfMonth == 30 && duration >= 150 ->
                ContractType.FIXED_TERM_UNTIL_30_JUNE
            else -> ContractType.SHORT_SUBSTITUTION
        }
    }

    fun resolve(services: List<ServicePeriod>, asOf: LocalDate): ResolvedLegalStatus? {
        val classified = services.filter { it.isClassified }
        if (classified.isEmpty()) return null
        val running = classified.filter { !asOf.isBefore(it.start) && !asOf.isAfter(it.end) }

        val activePermanent = running
            .filter { inferContractType(it) == ContractType.PERMANENT }
            .maxByOrNull { it.start }
        val activeNonPermanent = running
            .filter { inferContractType(it) != ContractType.PERMANENT }
            .maxByOrNull { it.start }

        val isArt70 = activePermanent != null &&
            activeNonPermanent != null &&
            !sameTrack(activePermanent, activeNonPermanent)

        val primary = when {
            isArt70 -> activeNonPermanent
            activePermanent != null -> activePermanent
            activeNonPermanent != null -> activeNonPermanent
            else -> classified.filter { !it.start.isAfter(asOf) }.maxByOrNull { it.end }
                ?: classified.minByOrNull { it.start }
                ?: return null
        }

        val effectiveContract = inferContractType(primary)
        val keptTenure = if (isArt70) activePermanent else null
        val returnsToTenure = if (isArt70 && keptTenure != null && primary.end.isBefore(keptTenure.end)) {
            primary.end.plusDays(1)
        } else {
            null
        }

        val sy = ThirdBandEngine.schoolYearOf(asOf)
        val syStart = LocalDate.of(sy, 9, 1)
        val syEnd = LocalDate.of(sy + 1, 8, 31)
        val yearIntervals = classified.flatMap {
            CareerEngine.pieces(maxOf(it.start, syStart), minOf(it.end, minOf(asOf, syEnd)), emptyList())
        }
        val daysThisYear = CareerEngine.merge(yearIntervals)
            .sumOf { ChronoUnit.DAYS.between(it.start, it.endInclusive) + 1 }
            .toInt()

        val seniorTier = effectiveContract == ContractType.PERMANENT ||
            keptTenure != null ||
            hasThreeValidServiceYears(classified, asOf)

        val staffCategory = if (primary.role == null && primary.kind == ServiceKind.OTHER_SCHOOL) {
            StaffCategory.TEACHER
        } else {
            StaffCategory.ATA
        }

        return ResolvedLegalStatus(
            activePeriod = primary,
            effectiveContract = effectiveContract,
            staffCategory = staffCategory,
            activeRole = primary.role,
            isArt70Leave = isArt70,
            keptTenurePeriod = keptTenure,
            returnsToTenureOn = returnsToTenure,
            seniorVacationTier = seniorTier,
            daysThisSchoolYear = daysThisYear,
        )
    }

    fun hasThreeValidServiceYears(services: List<ServicePeriod>, asOf: LocalDate): Boolean {
        val schoolServices = services.filter {
            it.isClassified &&
                it.kind != ServiceKind.STATE_ADMINISTRATION &&
                it.sector == SchoolSector.STATE &&
                !it.start.isAfter(asOf)
        }
        if (schoolServices.isEmpty()) return false
        val merged = CareerEngine.merge(
            schoolServices.map { it.start..minOf(it.end, asOf) },
        )
        val totalCommercialDays = merged.sumOf(CareerEngine::commercialDays)
        if (totalCommercialDays >= SeniorCommercialDaysThreshold) return true

        val daysByYear = mutableMapOf<Int, Int>()
        for (interval in merged) {
            var cursor = interval.start
            while (!cursor.isAfter(interval.endInclusive)) {
                val sy = ThirdBandEngine.schoolYearOf(cursor)
                val yearEnd = minOf(interval.endInclusive, LocalDate.of(sy + 1, 8, 31))
                val days = (ChronoUnit.DAYS.between(cursor, yearEnd) + 1).toInt()
                daysByYear[sy] = (daysByYear[sy] ?: 0) + days
                cursor = yearEnd.plusDays(1)
            }
        }
        return daysByYear.values.count { it >= ValidYearDays } >= SeniorYearsThreshold
    }

    private fun sameTrack(a: ServicePeriod, b: ServicePeriod): Boolean =
        a.role == b.role && (a.kind == ServiceKind.STATE_ADMINISTRATION) == (b.kind == ServiceKind.STATE_ADMINISTRATION)
}
