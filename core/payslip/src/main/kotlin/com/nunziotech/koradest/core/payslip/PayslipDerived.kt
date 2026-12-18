package com.nunziotech.koradest.core.payslip

object PayslipDerived {

    fun socialSecurityCents(items: List<PayslipItem>, subtotals: PayslipSubtotals): Long =
        subtotals.socialSecurityCents
            ?: items.filter { it.section == PayslipSection.SOCIAL_SECURITY }.sumOf { it.amountCents }

    fun taxNetCents(items: List<PayslipItem>, subtotals: PayslipSubtotals): Long {
        val lines = items.filter { it.section == PayslipSection.TAX }.sumOf { it.amountCents }
        return subtotals.taxNetCents
            ?: subtotals.taxDeductionsCents?.let { (lines - it).coerceAtLeast(0L) }
            ?: lines
    }
}
