package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.domain.rules.FiscalYearRulesRegistry
import com.nunziotech.koradest.core.model.RentContractType
import kotlin.math.roundToLong

object FiscalRules {

    const val MedicalFranchiseCents = 12_911L
    const val MortgageInterestCapCents = 400_000L
    const val InsuranceCapCents = 53_000L
    const val TransportCapCents = 25_000L
    const val ChildSportCapPerChildCents = 21_000L
    const val VeterinaryFranchiseCents = 12_911L
    const val VeterinaryCapCents = 55_000L
    const val FondoEsperoDeductibleCapCents = 516_457L
    const val CartaDocenteAnnualCents = 50_000L
    const val IntegrativeTreatmentMaxCents = 120_000L

    fun educationCapPerChildCents(taxYear: Int): Long =
        FiscalYearRulesRegistry.forYear(taxYear).educationCapPerChildCents

    fun pensionFundDeductionCapCents(taxYear: Int): Long =
        FiscalYearRulesRegistry.forYear(taxYear).pensionFundDeductionCapCents

    fun grossIrpefCents(taxableIncomeCents: Long, taxYear: Int): Long {
        if (taxableIncomeCents <= 0L) return 0L
        var lower = 0L
        var total = 0L
        for (bracket in FiscalYearRulesRegistry.forYear(taxYear).brackets) {
            val upper = bracket.upToCents ?: Long.MAX_VALUE
            val slice = (minOf(taxableIncomeCents, upper) - lower).coerceAtLeast(0L)
            total += slice * bracket.ratePercent
            if (taxableIncomeCents <= upper) break
            lower = upper
        }
        return total / 100L
    }

    fun netIrpefCents(taxableIncomeCents: Long, taxYear: Int, workDays: Int = 365, fixedTerm: Boolean = false): Long =
        (grossIrpefCents(taxableIncomeCents, taxYear) - employmentDeductionCents(taxableIncomeCents, workDays, fixedTerm))
            .coerceAtLeast(0L)

    fun marginalRatePercent(taxableIncomeCents: Long, taxYear: Int): Int {
        val brackets = FiscalYearRulesRegistry.forYear(taxYear).brackets
        val match = brackets.firstOrNull { it.upToCents == null || taxableIncomeCents <= it.upToCents } ?: brackets.last()
        return match.ratePercent.toInt()
    }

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

    fun rentDeductionCents(
        taxableIncomeCents: Long,
        annualRentCents: Long,
        rentType: RentContractType,
        userAge: Int?,
    ): Long {
        if (annualRentCents <= 0L || taxableIncomeCents <= 0L) return 0L
        val lowThreshold = 1_549_371L
        val highThreshold = 3_098_741L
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

    private fun spouseBandSupplementCents(taxableIncomeCents: Long): Long = when {
        taxableIncomeCents in 2_900_001L..2_920_000L -> 1_000L
        taxableIncomeCents in 2_920_001L..3_470_000L -> 2_000L
        taxableIncomeCents in 3_470_001L..3_500_000L -> 3_000L
        taxableIncomeCents in 3_500_001L..3_510_000L -> 2_000L
        taxableIncomeCents in 3_510_001L..3_520_000L -> 1_000L
        else -> 0L
    }

    fun spouseDeductionCents(taxableIncomeCents: Long): Long = when {
        taxableIncomeCents <= 0L || taxableIncomeCents >= 8_000_000L -> 0L
        taxableIncomeCents <= 1_500_000L -> {
            (80_000.0 - 11_000.0 * (taxableIncomeCents.toDouble() / 1_500_000.0)).roundToLong()
        }
        taxableIncomeCents <= 4_000_000L -> 69_000L + spouseBandSupplementCents(taxableIncomeCents)
        else -> (69_000.0 * ((8_000_000.0 - taxableIncomeCents.toDouble()) / 4_000_000.0)).roundToLong()
    }

    fun childDeductionEligible(ageAtYearEnd: Int, taxYear: Int, hasDisability: Boolean): Boolean = when {
        ageAtYearEnd < 21 -> false
        taxYear < 2025 -> true
        else -> ageAtYearEnd < 30 || hasDisability
    }

    fun renovationRatePercent(taxYear: Int, mainResidence: Boolean): Int = when {
        taxYear <= 2024 -> 50
        taxYear <= 2026 -> if (mainResidence) 50 else 36
        else -> if (mainResidence) 36 else 30
    }

    const val RenovationSpendCapCents = 9_600_000L

    fun childOver21DeductionCents(taxableIncomeCents: Long, childrenOver21Count: Int): Long {
        if (childrenOver21Count <= 0 || taxableIncomeCents <= 0L) return 0L
        val threshold = 9_500_000L + (childrenOver21Count - 1) * 1_500_000L
        if (taxableIncomeCents >= threshold) return 0L
        val perChild = (95_000.0 * ((threshold - taxableIncomeCents).toDouble() / threshold.toDouble())).roundToLong()
        return (perChild * childrenOver21Count).coerceAtLeast(0L)
    }

    private const val AuuFullThresholdCents = 1_746_851L
    private const val AuuMinThresholdCents = 4_658_271L
    private const val AuuMaxMinorCents = 20_380L
    private const val AuuMinMinorCents = 5_830L

    fun estimateMonthlyAuuCents(
        iseeCents: Long?,
        minorChildrenCount: Int,
        adultChildren18To20Count: Int,
        under1ChildrenCount: Int,
        disabledChildrenCount: Int,
    ): Long {
        val totalEligible = minorChildrenCount + adultChildren18To20Count
        if (totalEligible <= 0) return 0L
        val isee = iseeCents ?: Long.MAX_VALUE
        val minorBase = when {
            isee <= AuuFullThresholdCents -> AuuMaxMinorCents
            isee >= AuuMinThresholdCents -> AuuMinMinorCents
            else -> {
                val span = AuuMinThresholdCents - AuuFullThresholdCents
                val reduction = ((AuuMaxMinorCents - AuuMinMinorCents) * (isee - AuuFullThresholdCents) * 2L + span) / (2L * span)
                AuuMaxMinorCents - reduction
            }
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
        val under1Bonus = under1ChildrenCount * (minorBase / 2L)
        val disabilityBonus = disabledChildrenCount * 10_500L
        return minorChildrenCount * minorBase +
            adultChildren18To20Count * adultBase +
            thirdChildBonus +
            under1Bonus +
            disabilityBonus
    }
}
