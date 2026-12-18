package com.nunziotech.koradest.core.domain.calc

data class GrossNetBreakdown(
    val grossCents: Long,
    val socialCents: Long,
    val taxableCents: Long,
    val irpefCents: Long,
    val surchargeCents: Long,
    val netCents: Long,
    val marginalRatePercent: Int,
)

object GrossNetCalculator {
    const val DefaultSocialBasisPoints = 915

    fun annual(
        grossCents: Long,
        taxYear: Int,
        socialBasisPoints: Int = DefaultSocialBasisPoints,
        surchargeBasisPoints: Int = 0,
        workDays: Int = 365,
        fixedTerm: Boolean = false,
    ): GrossNetBreakdown {
        val gross = grossCents.coerceAtLeast(0L)
        val social = gross * socialBasisPoints / 10_000L
        val taxable = gross - social
        val deduction = FiscalRules.employmentDeductionCents(taxable, workDays, fixedTerm)
        val irpef = (FiscalRules.grossIrpefCents(taxable, taxYear) - deduction).coerceAtLeast(0L)
        val surcharge = taxable * surchargeBasisPoints / 10_000L
        return GrossNetBreakdown(
            grossCents = gross,
            socialCents = social,
            taxableCents = taxable,
            irpefCents = irpef,
            surchargeCents = surcharge,
            netCents = taxable - irpef - surcharge,
            marginalRatePercent = FiscalRules.marginalRatePercent(taxable, taxYear),
        )
    }

    fun extraNetCents(
        baseGrossCents: Long,
        extraGrossCents: Long,
        taxYear: Int,
        socialBasisPoints: Int = DefaultSocialBasisPoints,
        surchargeBasisPoints: Int = 0,
    ): Long {
        val before = annual(baseGrossCents, taxYear, socialBasisPoints, surchargeBasisPoints)
        val after = annual(baseGrossCents + extraGrossCents, taxYear, socialBasisPoints, surchargeBasisPoints)
        return after.netCents - before.netCents
    }
}
