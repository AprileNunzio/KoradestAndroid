package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.RentContractType
import kotlin.math.roundToLong

/**
 * Versioned Italian fiscal rules (TUIR, Legge di Bilancio 2024-2026, D.Lgs. 230/2021).
 * All monetary amounts are in euro cents.
 */
object FiscalRules {

    const val MedicalFranchiseCents = 12_911L // €129,11 (art. 15 c.1 lett. c TUIR)
    const val MortgageInterestCapCents = 400_000L // €4.000,00 (art. 15 c.1 lett. b TUIR)
    const val InsuranceCapCents = 53_000L // €530,00 (art. 15 c.1 lett. f TUIR)
    const val TransportCapCents = 25_000L // €250,00 (art. 15 c.1 lett. i-decies TUIR)
    const val ChildSportCapPerChildCents = 21_000L // €210,00 per figlio 5-18 anni (art. 15 c.1 lett. i-quinquies TUIR)
    const val VeterinaryFranchiseCents = 12_911L // €129,11
    const val VeterinaryCapCents = 55_000L // €550,00 (art. 15 c.1 lett. c-bis TUIR)
    const val FondoEsperoDeductibleCapCents = 516_457L // €5.164,57 (art. 8 c.4 D.Lgs. 252/2005)
    const val CartaDocenteAnnualCents = 50_000L // €500,00 (L. 107/2015, estesa 31/08 e 30/06)
    const val IntegrativeTreatmentMaxCents = 120_000L // €1.200,00 (D.L. 3/2020)

    fun educationCapPerChildCents(taxYear: Int): Long =
        if (taxYear >= 2025) 100_000L else 80_000L // €1.000 dal 2025 (L. 207/2024), €800 fino al 2024

    /**
     * Progressive gross IRPEF (art. 11 TUIR).
     * 2024-2025: 23% up to €28k, 35% €28k-€50k, 43% >€50k (D.Lgs. 216/2023 & L. 207/2024).
     * 2026+: 23% up to €28k, 33% €28k-€50k, 43% >€50k (Legge di Bilancio 2026).
     */
    fun grossIrpefCents(taxableIncomeCents: Long, taxYear: Int): Long {
        if (taxableIncomeCents <= 0L) return 0L
        val middleRate = if (taxYear >= 2026) 33L else 35L
        val firstBracket = minOf(taxableIncomeCents, 2_800_000L)
        val secondBracket = (minOf(taxableIncomeCents, 5_000_000L) - 2_800_000L).coerceAtLeast(0L)
        val thirdBracket = (taxableIncomeCents - 5_000_000L).coerceAtLeast(0L)
        return (firstBracket * 23L + secondBracket * middleRate + thirdBracket * 43L) / 100L
    }

    fun marginalRatePercent(taxableIncomeCents: Long, taxYear: Int): Int = when {
        taxableIncomeCents <= 2_800_000L -> 23
        taxableIncomeCents <= 5_000_000L -> if (taxYear >= 2026) 33 else 35
        else -> 43
    }

    /**
     * Employment income tax deduction (art. 13 TUIR, riforma 2024+).
     */
    fun employmentDeductionCents(
        taxableIncomeCents: Long,
        workDays: Int = 365,
        fixedTerm: Boolean = false,
    ): Long {
        if (taxableIncomeCents <= 0L || workDays <= 0) return 0L
        val days = workDays.coerceIn(1, 365)
        val ratio = days.toDouble() / 365.0
        val income = taxableIncomeCents.toDouble()
        val annualBase = when {
            taxableIncomeCents <= 1_500_000L -> {
                val minFloor = if (fixedTerm) 138_000L else 69_000L
                return maxOf((195_500.0 * ratio).roundToLong(), minFloor)
            }
            taxableIncomeCents <= 2_800_000L -> {
                191_000.0 + 119_000.0 * ((2_800_000.0 - income) / 1_300_000.0)
            }
            taxableIncomeCents <= 5_000_000L -> {
                191_000.0 * ((5_000_000.0 - income) / 2_200_000.0)
            }
            else -> 0.0
        }
        val extra65 = if (taxableIncomeCents in 2_500_001L..3_500_000L) 6_500L else 0L
        return (annualBase * ratio).roundToLong() + extra65
    }

    /**
     * New Cuneo Fiscale 2025+ (L. 207/2024, art. 1 commi 4-9):
     * - Income <= €20.000: tax-free cash bonus (7.1% / 5.3% / 4.8%)
     * - Income €20.000 - €40.000: additional IRPEF deduction (€1.000 up to €32k, tapering to €0 at €40k)
     */
    fun cuneo2025AdditionalDeductionCents(taxableIncomeCents: Long, taxYear: Int): Long {
        if (taxYear < 2025 || taxableIncomeCents <= 2_000_000L || taxableIncomeCents > 4_000_000L) return 0L
        if (taxableIncomeCents <= 3_200_000L) return 100_000L
        val ratio = (4_000_000.0 - taxableIncomeCents.toDouble()) / 800_000.0
        return (100_000.0 * ratio).roundToLong().coerceAtLeast(0L)
    }

    fun cuneo2025TaxFreeBonusCents(taxableIncomeCents: Long, taxYear: Int): Long {
        if (taxYear < 2025 || taxableIncomeCents <= 0L || taxableIncomeCents > 2_000_000L) return 0L
        val rateThousandths = when {
            taxableIncomeCents <= 850_000L -> 71L
            taxableIncomeCents <= 1_500_000L -> 53L
            else -> 48L
        }
        return (taxableIncomeCents * rateThousandths) / 1_000L
    }

    /**
     * Trattamento Integrativo (ex Bonus Renzi, D.L. 3/2020):
     * - Full €1.200 if income <= €15.000 and gross IRPEF > (employment deduction - €75)
     * - Between €15.000 and €28.000 only if specific deductions exceed gross IRPEF (up to €1.200)
     * - €0 above €28.000
     */
    fun integrativeTreatmentEntitlementCents(
        taxableIncomeCents: Long,
        grossIrpefCents: Long,
        employmentDeductionCents: Long,
        eligibleOtherDeductionsCents: Long,
    ): Long {
        if (taxableIncomeCents <= 0L || taxableIncomeCents > 2_800_000L) return 0L
        if (taxableIncomeCents <= 1_500_000L) {
            return if (grossIrpefCents > (employmentDeductionCents - 7_500L)) IntegrativeTreatmentMaxCents else 0L
        }
        val totalDeductions = employmentDeductionCents + eligibleOtherDeductionsCents
        return if (totalDeductions > grossIrpefCents) {
            (totalDeductions - grossIrpefCents).coerceAtMost(IntegrativeTreatmentMaxCents)
        } else {
            0L
        }
    }

    /**
     * Rent tax deduction (art. 16 TUIR).
     */
    fun rentDeductionCents(
        taxableIncomeCents: Long,
        annualRentCents: Long,
        rentType: RentContractType,
        userAge: Int?,
    ): Long {
        if (annualRentCents <= 0L || taxableIncomeCents <= 0L) return 0L
        val lowThreshold = 1_549_371L // €15.493,71
        val highThreshold = 3_098_741L // €30.987,41
        return when (rentType) {
            RentContractType.UNDER_31 -> {
                if ((userAge != null && userAge >= 31) || taxableIncomeCents > lowThreshold) 0L
                else ((annualRentCents * 20L) / 100L).coerceIn(99_160L, 200_000L)
            }
            RentContractType.TRANSFERRED_WORKER -> when {
                taxableIncomeCents <= lowThreshold -> 99_160L
                taxableIncomeCents <= highThreshold -> 49_580L
                else -> 0L
            }
            RentContractType.AGREED_CANON -> when {
                taxableIncomeCents <= lowThreshold -> 49_580L
                taxableIncomeCents <= highThreshold -> 24_790L
                else -> 0L
            }
            RentContractType.FREE_MARKET -> when {
                taxableIncomeCents <= lowThreshold -> 30_000L
                taxableIncomeCents <= highThreshold -> 15_000L
                else -> 0L
            }
        }
    }

    /**
     * Spouse dependent deduction (art. 12 c.1 lett. a TUIR, simplified).
     */
    fun spouseDeductionCents(taxableIncomeCents: Long): Long = when {
        taxableIncomeCents <= 0L || taxableIncomeCents >= 8_000_000L -> 0L
        taxableIncomeCents <= 1_500_000L -> {
            (80_000.0 - 11_000.0 * (taxableIncomeCents.toDouble() / 1_500_000.0)).roundToLong()
        }
        taxableIncomeCents <= 4_000_000L -> 69_000L
        else -> (69_000.0 * ((8_000_000.0 - taxableIncomeCents.toDouble()) / 4_000_000.0)).roundToLong()
    }

    /**
     * Dependent child >= 21 years old deduction (art. 12 c.1 lett. c TUIR, post-AUU).
     */
    fun childOver21DeductionCents(taxableIncomeCents: Long, childrenOver21Count: Int): Long {
        if (childrenOver21Count <= 0 || taxableIncomeCents <= 0L) return 0L
        val threshold = 9_500_000L + (childrenOver21Count - 1) * 1_500_000L
        if (taxableIncomeCents >= threshold) return 0L
        val perChild = (95_000.0 * ((threshold - taxableIncomeCents).toDouble() / threshold.toDouble())).roundToLong()
        return (perChild * childrenOver21Count).coerceAtLeast(0L)
    }

    /**
     * Estimated monthly Assegno Unico Universale (D.Lgs. 230/2021, 2025-2026 ISTAT-indexed values).
     */
    fun estimateMonthlyAuuCents(
        iseeCents: Long?,
        minorChildrenCount: Int,
        adultChildren18To20Count: Int,
        under1ChildrenCount: Int,
        disabledChildrenCount: Int,
    ): Long {
        val totalEligible = minorChildrenCount + adultChildren18To20Count
        if (totalEligible <= 0) return 0L
        val isee = iseeCents ?: Long.MAX_VALUE // Without ISEE, INPS pays minimum tier
        val minorBase = when {
            isee <= 1_722_733L -> 20_100L // ~€201/mese
            isee <= 2_500_000L -> 16_000L
            isee <= 3_500_000L -> 11_500L
            isee <= 4_550_000L -> 7_500L
            else -> 5_750L // minimo senza ISEE o >€45.500
        }
        val adultBase = when {
            isee <= 1_722_733L -> 9_770L
            isee <= 2_500_000L -> 7_500L
            isee <= 3_500_000L -> 5_200L
            else -> 2_870L
        }
        val thirdChildBonus = if (totalEligible >= 3) {
            val perExtra = if (isee <= 1_722_733L) 9_770L else if (isee <= 4_550_000L) 5_000L else 1_720L
            (totalEligible - 2) * perExtra
        } else {
            0L
        }
        val under1Bonus = under1ChildrenCount * (minorBase / 2L) // +50% per figli <1 anno
        val disabilityBonus = disabledChildrenCount * 10_500L // maggiorazione media disabilità
        return minorChildrenCount * minorBase +
            adultChildren18To20Count * adultBase +
            thirdChildBonus +
            under1Bonus +
            disabilityBonus
    }
}
