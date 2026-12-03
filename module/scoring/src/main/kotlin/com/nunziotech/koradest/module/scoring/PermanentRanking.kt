package com.nunziotech.koradest.module.scoring

import java.time.LocalDate

enum class PermanentService { SAME_PROFILE, OTHER_SCHOOL, PUBLIC_ADMINISTRATION }

data class PermanentServiceLine(
    val service: PermanentService,
    val sector: SchoolSector,
    val days: Int,
    val months: Int,
    val monthlyMilli: Int,
) {
    val milli: Int get() = months * monthlyMilli
}

data class PermanentScore(
    val profile: AtaProfile,
    val gradeMilli: Int,
    val gradeMissing: Boolean,
    val culture: List<CultureLine>,
    val services: List<PermanentServiceLine>,
) {
    val cultureMilli: Int get() = gradeMilli + culture.sumOf { it.milli }
    val serviceMilli: Int get() = services.sumOf { it.milli }
    val totalMilli: Int get() = cultureMilli + serviceMilli
    val totalCentesimi: Int get() = (totalMilli + 5) / 10
}

object PermanentRanking {

    const val Reference = "O.M. 23 febbraio 2009 n. 21, allegati A/1-A/5"
    private const val SameProfileMilli = 500
    private const val PublicMilli = 50
    private const val MonthDays = 30
    private const val Fraction = 15
    private const val Degree = 2000
    private const val ShortDegree = 1800

    fun supports(profile: AtaProfile): Boolean = profile != AtaProfile.SCHOOL_OPERATOR

    fun score(profile: AtaProfile, input: ScoringProfile, asOf: LocalDate, unpaid: List<Interval>): PermanentScore? {
        if (!supports(profile)) return null
        val resolvedGrade = CareerApplications.resolvedAccessGrade(input, profile)
        val grade = gradeMilli(profile, resolvedGrade)
        return PermanentScore(
            profile = profile,
            gradeMilli = grade,
            gradeMissing = resolvedGrade == null,
            culture = culture(profile, input, asOf),
            services = services(profile, input, asOf, unpaid),
        )
    }

    private fun gradeMilli(profile: AtaProfile, grade: GradeFraction?): Int {
        val tenths = ThirdBandEngine.gradeMilli(grade)
        if (tenths == 0) return 0
        val decimal = (grade!!.numerator.toLong() * 10_000L / grade.denominator).toInt()
        return when (profile) {
            AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.TECHNICAL_ASSISTANT, AtaProfile.COOK, AtaProfile.NURSE ->
                (decimal + 5) / 10 * 10
            else -> when {
                decimal < 7000 -> 2000
                decimal < 8000 -> 2500
                decimal < 9000 -> 3000
                else -> 3500
            }
        }
    }

    private fun culture(profile: AtaProfile, input: ScoringProfile, asOf: LocalDate): List<CultureLine> {
        val titles = input.titles.filter { !it.obtainedOn.isAfter(asOf) }
        val items = input.culture + titles.mapNotNull { it.kind.culture }
        val fullDegree = CultureItem.DEGREE in input.culture || titles.any { it.kind == TitleKind.DEGREE }
        val degree = if (fullDegree) Degree else ShortDegree
        fun line(item: CultureItem, milli: Int): CultureLine? = CultureLine(item, milli).takeIf { item in items }
        return when (profile) {
            AtaProfile.ADMINISTRATIVE_ASSISTANT -> listOfNotNull(
                line(CultureItem.DEGREE, degree),
                line(CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE, 1500),
                line(CultureItem.TYPING_CERTIFICATE, 1000) ?: line(CultureItem.DIGITAL_CERTIFICATION, 1000),
                line(CultureItem.CONTEST_ELIGIBILITY, 1000),
            )
            AtaProfile.TECHNICAL_ASSISTANT, AtaProfile.COOK, AtaProfile.NURSE -> listOfNotNull(
                line(CultureItem.DEGREE, degree),
                line(CultureItem.CONTEST_ELIGIBILITY, 2000),
            )
            AtaProfile.WARDROBE_KEEPER -> listOfNotNull(
                line(CultureItem.DIPLOMA, 3000),
                line(CultureItem.CONTEST_ELIGIBILITY, 2000),
            )
            AtaProfile.FARM_OPERATOR -> listOfNotNull(line(CultureItem.DIPLOMA, 3000))
            AtaProfile.SCHOOL_COLLABORATOR, AtaProfile.SCHOOL_OPERATOR -> emptyList()
        }
    }

    private fun otherSchoolMilli(profile: AtaProfile): Int = when (profile) {
        AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.TECHNICAL_ASSISTANT, AtaProfile.COOK, AtaProfile.NURSE -> 100
        else -> 150
    }

    private fun services(
        profile: AtaProfile,
        input: ScoringProfile,
        asOf: LocalDate,
        unpaid: List<Interval>,
    ): List<PermanentServiceLine> {
        val grouped = input.services.filter { it.isClassified }.groupBy { period ->
            val category = when {
                period.kind == ServiceKind.STATE_ADMINISTRATION -> PermanentService.PUBLIC_ADMINISTRATION
                period.role == profile -> PermanentService.SAME_PROFILE
                else -> PermanentService.OTHER_SCHOOL
            }
            val sector = if (category == PermanentService.PUBLIC_ADMINISTRATION) SchoolSector.STATE else period.sector
            category to sector
        }
        fun monthly(key: Pair<PermanentService, SchoolSector>): Int {
            val full = when (key.first) {
                PermanentService.SAME_PROFILE -> SameProfileMilli
                PermanentService.OTHER_SCHOOL -> otherSchoolMilli(profile)
                PermanentService.PUBLIC_ADMINISTRATION -> PublicMilli
            }
            return if (key.second == SchoolSector.NON_STATE) full / 2 else full
        }
        val claimed = ArrayList<Interval>()
        return grouped.entries.sortedByDescending { monthly(it.key) }.mapNotNull { (key, periods) ->
            val pieces = CareerEngine.merge(
                periods.flatMap { CareerEngine.pieces(it.start, minOf(it.end, asOf), unpaid + claimed) },
            )
            claimed += pieces
            val days = pieces.sumOf(CareerEngine::commercialDays)
            val months = days / MonthDays + if (days % MonthDays > Fraction) 1 else 0
            PermanentServiceLine(key.first, key.second, days, months, monthly(key)).takeIf { days > 0 }
        }
    }
}
