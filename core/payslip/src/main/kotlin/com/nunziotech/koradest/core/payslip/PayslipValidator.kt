package com.nunziotech.koradest.core.payslip

internal object PayslipValidator {

    fun validate(
        header: PayslipHeader,
        items: List<PayslipItem>,
        subtotals: PayslipSubtotals,
        totals: PayslipTotals?,
        groupDeductions: Map<String, Long>,
        family: FamilyDeductions?,
    ): Pair<List<PayslipCheck>, Reliability> {
        if (totals == null) {
            return emptyList<PayslipCheck>() to Reliability.LOW
        }
        val checks = ArrayList<PayslipCheck>()

        checks.add(equal("net_identity", true, totals.earningsCents - totals.deductionsCents, totals.netCents))

        val earningsSum = items.filter { it.column == AmountColumn.EARNING }.sumOf { it.amountCents }
        val flatDeductions = items
            .filter { it.section != PayslipSection.SOCIAL_SECURITY && it.section != PayslipSection.TAX }
            .filter { it.column == AmountColumn.DEDUCTION }
            .sumOf { it.amountCents }
        val socialSum = subtotals.socialSecurityCents
            ?: items.filter { it.section == PayslipSection.SOCIAL_SECURITY }.sumOf { it.amountCents }
        val taxLines = items.filter { it.section == PayslipSection.TAX }.sumOf { it.amountCents }
        val taxNet = subtotals.taxNetCents
            ?: subtotals.taxDeductionsCents?.let { (taxLines - it).coerceAtLeast(0L) }
            ?: taxLines

        checks.add(equal("earnings_sum", true, earningsSum, totals.earningsCents))
        checks.add(equal("deductions_sum", true, socialSum + taxNet + flatDeductions, totals.deductionsCents))

        subtotals.socialSecurityCents?.let { subtotal ->
            val lines = items.filter { it.section == PayslipSection.SOCIAL_SECURITY }.sumOf { it.amountCents }
            checks.add(equal("social_security_lines", false, lines, subtotal))
        }
        if (subtotals.taxDeductionsCents != null && subtotals.taxNetCents != null) {
            checks.add(equal("tax_net", false, (taxLines - subtotals.taxDeductionsCents).coerceAtLeast(0L), subtotals.taxNetCents))
        }
        groupDeductions["previdenziali"]?.let { checks.add(equal("summary_social_security", false, socialSum, it)) }
        groupDeductions["fiscali"]?.let { checks.add(equal("summary_tax", false, taxNet, it)) }

        val taxableBases = items.filter { it.section == PayslipSection.TAX }.mapNotNull { it.baseCents }.sum()
        if (taxableBases > 0L) {
            val earningDebits = items
                .filter { it.section == PayslipSection.EARNINGS && it.column == AmountColumn.DEDUCTION }
                .sumOf { it.amountCents }
            checks.add(equal("taxable_base", false, totals.earningsCents - socialSum - earningDebits, taxableBases))
        }
        if (family != null) {
            checks.add(
                equal(
                    "family_deductions_total",
                    false,
                    family.workerCents + family.spouseCents + family.childrenCents + family.otherDependentsCents,
                    family.totalCents,
                ),
            )
        }

        val criticalFailed = checks.any { it.critical && !it.passed }
        val minorFailed = checks.any { !it.critical && !it.passed }
        val unclassified = items.any { it.category == PayslipCategory.UNCLASSIFIED }
        val reliability = when {
            criticalFailed || header.period == null -> Reliability.LOW
            minorFailed || unclassified -> Reliability.MEDIUM
            else -> Reliability.HIGH
        }
        return checks to reliability
    }

    private fun equal(id: String, critical: Boolean, expected: Long, actual: Long) =
        PayslipCheck(id, critical, expected == actual, expected, actual)
}
