package com.nunziotech.koradest.core.domain.rules

data class FiscalYearRules(
    val year: Int,
    val firstBracketLimitCents: Long,
    val secondBracketLimitCents: Long,
    val firstRatePercent: Long,
    val secondRatePercent: Long,
    val thirdRatePercent: Long,
    val pensionFundDeductionCapCents: Long,
    val educationCapPerChildCents: Long,
    val naspiThresholdCents: Long,
    val naspiCapCents: Long,
    val source: String,
)

object FiscalYearRulesRegistry {

    private val Rules: Map<Int, FiscalYearRules> = listOf(
        FiscalYearRules(
            year = 2024,
            firstBracketLimitCents = 2_800_000L,
            secondBracketLimitCents = 5_000_000L,
            firstRatePercent = 23L,
            secondRatePercent = 35L,
            thirdRatePercent = 43L,
            pensionFundDeductionCapCents = 516_457L,
            educationCapPerChildCents = 80_000L,
            naspiThresholdCents = 142_521L,
            naspiCapCents = 155_042L,
            source = "L. 213/2023; art. 10 c.1 lett. e-bis TUIR; circolare INPS annuale NASpI",
        ),
        FiscalYearRules(
            year = 2025,
            firstBracketLimitCents = 2_800_000L,
            secondBracketLimitCents = 5_000_000L,
            firstRatePercent = 23L,
            secondRatePercent = 35L,
            thirdRatePercent = 43L,
            pensionFundDeductionCapCents = 516_457L,
            educationCapPerChildCents = 100_000L,
            naspiThresholdCents = 143_661L,
            naspiCapCents = 156_282L,
            source = "L. 207/2024; art. 10 c.1 lett. e-bis TUIR; circolare INPS annuale NASpI",
        ),
        FiscalYearRules(
            year = 2026,
            firstBracketLimitCents = 2_800_000L,
            secondBracketLimitCents = 5_000_000L,
            firstRatePercent = 23L,
            secondRatePercent = 33L,
            thirdRatePercent = 43L,
            pensionFundDeductionCapCents = 530_000L,
            educationCapPerChildCents = 100_000L,
            naspiThresholdCents = 145_672L,
            naspiCapCents = 158_470L,
            source = "L. di bilancio 2026; circolare INPS annuale NASpI",
        ),
    ).associateBy { it.year }

    val supportedYears: List<Int> get() = Rules.keys.sorted()

    fun isSupported(year: Int): Boolean = year in Rules

    fun forYear(year: Int): FiscalYearRules {
        val first = supportedYears.first()
        val last = supportedYears.last()
        return Rules.getValue(year.coerceIn(first, last))
    }
}
