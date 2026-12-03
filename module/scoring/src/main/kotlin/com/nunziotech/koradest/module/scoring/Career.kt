package com.nunziotech.koradest.module.scoring

import java.time.LocalDate

typealias Interval = ClosedRange<LocalDate>

data class PermanentRequirement(
    val days: Int,
    val requiredDays: Int,
    val daysWithPlanned: Int,
    val reachedOn: LocalDate?,
    val ongoing: Boolean,
) {
    val reached: Boolean get() = days >= requiredDays
    val missingDays: Int get() = (requiredDays - days).coerceAtLeast(0)
    val progress: Float get() = (days.toFloat() / requiredDays).coerceIn(0f, 1f)
}

data class ScorePoint(
    val date: LocalDate,
    val result: ThirdBandResult,
    val requirementDays: Int,
)

object CareerEngine {

    const val RequiredDays = 23 * 30 + 16
    private const val CommercialMonth = 30
    private const val CommercialYear = 360
    private const val ProjectionYears = 3

    private val AtaProfile.level: Int
        get() = when (this) {
            AtaProfile.SCHOOL_COLLABORATOR -> 0
            AtaProfile.SCHOOL_OPERATOR, AtaProfile.FARM_OPERATOR -> 1
            AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.TECHNICAL_ASSISTANT, AtaProfile.COOK,
            AtaProfile.NURSE, AtaProfile.WARDROBE_KEEPER,
            -> 2
        }

    fun countsForRequirement(target: AtaProfile, period: ServicePeriod): Boolean {
        if (!period.isClassified) return false
        val role = period.role ?: return false
        return period.sector == SchoolSector.STATE && period.kind != ServiceKind.STATE_ADMINISTRATION &&
            (role == target || role.level == target.level + 1)
    }

    fun prepare(target: AtaProfile, input: ScoringProfile, asOf: LocalDate, unpaid: List<Interval>): ScoringProfile {
        val services = input.services.filter { it.isClassified }.flatMap { period ->
            val role = period.role
            val kind = when {
                period.kind == ServiceKind.STATE_ADMINISTRATION -> ServiceKind.STATE_ADMINISTRATION
                role == target -> ServiceKind.PROFILE_SPECIFIC
                else -> ServiceKind.OTHER_SCHOOL
            }
            pieces(period.start, minOf(period.end, asOf), unpaid).mapIndexed { index, piece ->
                period.copy(id = "${period.id}#$index", kind = kind, start = piece.start, end = piece.endInclusive)
            }
        }
        val culture = input.culture + input.titles
            .filter { !it.obtainedOn.isAfter(asOf) }
            .mapNotNull { it.kind.culture }
        val resolvedGrade = CareerApplications.resolvedAccessGrade(input, target)
        return input.copy(grade = resolvedGrade, services = services, culture = culture)
    }

    fun score(target: AtaProfile, input: ScoringProfile, asOf: LocalDate, unpaid: List<Interval>): ThirdBandResult {
        val decree = CareerApplications.activeDecreeForProfile(input, target)
        return ThirdBandEngine.evaluate(target, prepare(target, input, asOf, unpaid), decreeId = decree, asOf = asOf)
    }

    fun requirementDays(
        target: AtaProfile,
        input: ScoringProfile,
        asOf: LocalDate,
        unpaid: List<Interval>,
    ): Int {
        val counted = input.services
            .filter { countsForRequirement(target, it) }
            .flatMap { pieces(it.start, minOf(it.end, asOf), unpaid) }
        return merge(counted).sumOf(::commercialDays)
    }

    fun requirement(
        target: AtaProfile,
        input: ScoringProfile,
        today: LocalDate,
        unpaid: List<Interval>,
    ): PermanentRequirement {
        val counted = input.services.filter { countsForRequirement(target, it) }
        val last = counted.maxOfOrNull { it.end }
        val first = counted.minOfOrNull { it.start }
        val days = requirementDays(target, input, today, unpaid)
        val planned = if (last == null) days else requirementDays(target, input, maxOf(last, today), unpaid)
        var reachedOn: LocalDate? = null
        if (first != null && last != null && planned >= RequiredDays) {
            var low: LocalDate = first
            var high: LocalDate = last
            while (low < high) {
                val middle = LocalDate.ofEpochDay((low.toEpochDay() + high.toEpochDay()) / 2)
                if (requirementDays(target, input, middle, unpaid) >= RequiredDays) {
                    high = middle
                } else {
                    low = middle.plusDays(1)
                }
            }
            reachedOn = low
        }
        return PermanentRequirement(
            days = days,
            requiredDays = RequiredDays,
            daysWithPlanned = planned,
            reachedOn = reachedOn,
            ongoing = counted.any { today in it.start..it.end },
        )
    }

    fun projectionDates(input: ScoringProfile, today: LocalDate): List<LocalDate> {
        val endOfYear = LocalDate.of(ThirdBandEngine.schoolYearOf(today) + 1, 8, 31)
        val years = (0 until ProjectionYears).map { endOfYear.plusYears(it.toLong()) }
        val planned = (input.services.map { it.end } + input.titles.map { it.obtainedOn }).filter { it.isAfter(today) }
        return (listOf(today) + years + listOfNotNull(planned.maxOrNull())).distinct().sorted()
    }

    fun projection(target: AtaProfile, input: ScoringProfile, today: LocalDate, unpaid: List<Interval>): List<ScorePoint> =
        projectionDates(input, today).map { date ->
            ScorePoint(date, score(target, input, date, unpaid), requirementDays(target, input, date, unpaid))
        }

    fun commercialDays(interval: Interval): Int {
        val start = interval.start
        val end = interval.endInclusive.plusDays(1)
        return (end.year - start.year) * CommercialYear + (end.monthValue - start.monthValue) * CommercialMonth +
            (minOf(end.dayOfMonth, CommercialMonth) - minOf(start.dayOfMonth, CommercialMonth))
    }

    fun pieces(start: LocalDate, end: LocalDate, removed: List<Interval>): List<Interval> {
        if (end.isBefore(start)) return emptyList()
        return merge(removed).fold(listOf<Interval>(start..end)) { current, gap ->
            current.flatMap { piece ->
                if (gap.endInclusive < piece.start || gap.start > piece.endInclusive) {
                    listOf(piece)
                } else {
                    buildList {
                        if (gap.start > piece.start) add(piece.start..gap.start.minusDays(1))
                        if (gap.endInclusive < piece.endInclusive) add(gap.endInclusive.plusDays(1)..piece.endInclusive)
                    }
                }
            }
        }
    }

    fun merge(intervals: List<Interval>): List<Interval> {
        val result = ArrayList<Interval>()
        intervals.filter { !it.isEmpty() }.sortedBy { it.start }.forEach { next ->
            val previous = result.lastOrNull()
            if (previous != null && !next.start.isAfter(previous.endInclusive.plusDays(1))) {
                result[result.lastIndex] = previous.start..maxOf(previous.endInclusive, next.endInclusive)
            } else {
                result += next
            }
        }
        return result
    }
}
