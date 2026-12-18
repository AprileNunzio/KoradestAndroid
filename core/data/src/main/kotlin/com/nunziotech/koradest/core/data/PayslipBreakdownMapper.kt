package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import com.nunziotech.koradest.core.payslip.AmountColumn
import com.nunziotech.koradest.core.payslip.ParsedPayslip
import com.nunziotech.koradest.core.payslip.PayslipDerived
import com.nunziotech.koradest.core.payslip.PayslipItem
import com.nunziotech.koradest.core.payslip.PayslipSection
import com.nunziotech.koradest.core.payslip.Reliability

internal object PayslipBreakdownMapper {

    fun enrich(payslip: Payslip, parsed: ParsedPayslip?): Payslip? {
        if (parsed == null || parsed.reliability == Reliability.LOW) return null
        if (parsed.totals.netCents != payslip.netCents) return null
        val earnings = parsed.items.filter { it.column == AmountColumn.EARNING }.map(::line)
        val social = parsed.items.filter { it.section == PayslipSection.SOCIAL_SECURITY }.map(::line)
        val others = parsed.items
            .filter { it.section != PayslipSection.SOCIAL_SECURITY && it.section != PayslipSection.TAX }
            .filter { it.column == AmountColumn.DEDUCTION }
            .map(::line)
        val tax = PayslipDerived.taxNetCents(parsed.items, parsed.subtotals)
        val taxLines = if (tax > 0L) listOf(PayslipLine(TaxCode, TaxDescription, tax)) else emptyList()
        val deductions = social + taxLines + others
        if (earnings.sumOf { it.amountCents } != parsed.totals.earningsCents) return null
        if (deductions.sumOf { it.amountCents } != parsed.totals.deductionsCents) return null
        return payslip.copy(
            grossCents = parsed.totals.earningsCents,
            deductionsCents = parsed.totals.deductionsCents,
            earnings = earnings,
            deductions = deductions,
        )
    }

    private fun line(item: PayslipItem) = PayslipLine(item.code.orEmpty(), item.description, item.amountCents)

    private const val TaxCode = "IRPEF"
    private const val TaxDescription = "IRPEF al netto delle detrazioni"
}
