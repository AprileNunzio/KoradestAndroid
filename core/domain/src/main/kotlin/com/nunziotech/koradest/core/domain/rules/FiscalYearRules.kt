package com.nunziotech.koradest.core.domain.rules

data class TaxBracket(val upToCents: Long?, val ratePercent: Long)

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
    val brackets: List<TaxBracket> = listOf(
        TaxBracket(firstBracketLimitCents, firstRatePercent),
        TaxBracket(secondBracketLimitCents, secondRatePercent),
        TaxBracket(null, thirdRatePercent),
    ),
)

object FiscalYearRulesRegistry {

    private val Rules: Map<Int, FiscalYearRules> = listOf(
        FiscalYearRules(
            year = 2022,
            firstBracketLimitCents = 1_500_000L,
            secondBracketLimitCents = 2_800_000L,
            firstRatePercent = 23L,
            secondRatePercent = 25L,
            thirdRatePercent = 35L,
            pensionFundDeductionCapCents = 516_457L,
            educationCapPerChildCents = 80_000L,
            naspiThresholdCents = 125_087L,
            naspiCapCents = 136_077L,
            source = "art. 11 TUIR (quattro scaglioni 23/25/35/43%); circolare INPS annuale NASpI",
            brackets = listOf(
                TaxBracket(1_500_000L, 23L),
                TaxBracket(2_800_000L, 25L),
                TaxBracket(5_000_000L, 35L),
                TaxBracket(null, 43L),
            ),
        ),
        FiscalYearRules(
            year = 2023,
            firstBracketLimitCents = 1_500_000L,
            secondBracketLimitCents = 2_800_000L,
            firstRatePercent = 23L,
            secondRatePercent = 25L,
            thirdRatePercent = 35L,
            pensionFundDeductionCapCents = 516_457L,
            educationCapPerChildCents = 80_000L,
            naspiThresholdCents = 135_219L,
            naspiCapCents = 147_099L,
            source = "art. 11 TUIR (quattro scaglioni 23/25/35/43%); circolare INPS annuale NASpI",
            brackets = listOf(
                TaxBracket(1_500_000L, 23L),
                TaxBracket(2_800_000L, 25L),
                TaxBracket(5_000_000L, 35L),
                TaxBracket(null, 43L),
            ),
        ),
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
