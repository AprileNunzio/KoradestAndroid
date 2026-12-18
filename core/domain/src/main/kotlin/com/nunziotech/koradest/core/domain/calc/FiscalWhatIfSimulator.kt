package com.nunziotech.koradest.core.domain.calc

import kotlin.math.roundToLong

data class ExtraTaskSimulation(
    val grossCents: Long,
    val inpsCents: Long,
    val irpefDeltaCents: Long,
    val surtaxEstimateCents: Long,
    val netInPocketCents: Long,
    val effectiveTaxPercent: Double,
    val crossesBracketWarning: Boolean,
)

data class EsperoTopUpSimulation(
    val extraContributionCents: Long,
    val deductiblePortionCents: Long,
    val irpefSavingCents: Long,
    val realNetCostCents: Long,
    val marginalRatePercent: Int,
)

object FiscalWhatIfSimulator {

    private const val InpsEmployeeRate = 0.0915
    const val DefaultSurtaxRate = 0.020
    private const val AvgSurtaxRate = DefaultSurtaxRate

    fun simulateExtraTask(
        grossExtraCents: Long,
        currentAnnualTaxableIncomeCents: Long,
        taxYear: Int,
        surtaxRate: Double = AvgSurtaxRate,
    ): ExtraTaskSimulation {
        val gross = grossExtraCents.coerceAtLeast(0L)
        if (gross == 0L) {
            return ExtraTaskSimulation(0L, 0L, 0L, 0L, 0L, 0.0, false)
        }
        val baseIncome = currentAnnualTaxableIncomeCents.coerceAtLeast(0L)
        val inps = (gross * InpsEmployeeRate).roundToLong()
        val taxableExtra = (gross - inps).coerceAtLeast(0L)

        val beforeIrpef = FiscalRules.netIrpefCents(baseIncome, taxYear)
        val afterIrpef = FiscalRules.netIrpefCents(baseIncome + taxableExtra, taxYear)
        val irpefDelta = (afterIrpef - beforeIrpef).coerceAtLeast(0L)

        val surtax = (taxableExtra * surtaxRate).roundToLong()
        val net = (gross - inps - irpefDelta - surtax).coerceAtLeast(0L)
        val effectiveTax = ((gross - net).toDouble() / gross.toDouble()) * 100.0

        val beforeBracket = FiscalRules.marginalRatePercent(baseIncome, taxYear)
        val afterBracket = FiscalRules.marginalRatePercent(baseIncome + taxableExtra, taxYear)

        return ExtraTaskSimulation(
            grossCents = gross,
            inpsCents = inps,
            irpefDeltaCents = irpefDelta,
            surtaxEstimateCents = surtax,
            netInPocketCents = net,
            effectiveTaxPercent = effectiveTax,
            crossesBracketWarning = afterBracket > beforeBracket,
        )
    }

    fun simulateEsperoTopUp(
        extraVoluntaryCents: Long,
        alreadyContributedCents: Long,
        currentAnnualTaxableIncomeCents: Long,
        taxYear: Int,
    ): EsperoTopUpSimulation {
        val extra = extraVoluntaryCents.coerceAtLeast(0L)
        val headroom = (FiscalRules.pensionFundDeductionCapCents(taxYear) - alreadyContributedCents.coerceAtLeast(0L))
            .coerceAtLeast(0L)
        val deductible = extra.coerceAtMost(headroom)
        val marginal = FiscalRules.marginalRatePercent(currentAnnualTaxableIncomeCents.coerceAtLeast(0L), taxYear)
        val saving = (deductible * marginal) / 100L
        return EsperoTopUpSimulation(
            extraContributionCents = extra,
            deductiblePortionCents = deductible,
            irpefSavingCents = saving,
            realNetCostCents = (extra - saving).coerceAtLeast(0L),
            marginalRatePercent = marginal,
        )
    }
}
