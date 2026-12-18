package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.payslip.AmountColumn
import com.nunziotech.koradest.core.payslip.ParsedPayslip
import com.nunziotech.koradest.core.payslip.PayslipCategory
import com.nunziotech.koradest.core.payslip.PayslipDerived
import com.nunziotech.koradest.core.payslip.PayslipItem
import com.nunziotech.koradest.core.payslip.PayslipSection

internal object StructuredPayslipAnalysis {

    fun fromParsed(parsed: ParsedPayslip, messages: List<String>): PayslipPdfAnalysis {
        val items = ArrayList<PayslipPdfItem>()
        parsed.items.filter { it.section != PayslipSection.TAX }.forEach { item ->
            items.add(PayslipPdfItem(category(item), item.description, item.amountCents, item.column == AmountColumn.DEDUCTION))
        }
        val tax = PayslipDerived.taxNetCents(parsed.items, parsed.subtotals)
        if (tax > 0L) items.add(PayslipPdfItem(PayslipPdfCategory.IRPEF, TaxLabel, tax, true))
        val credit = parsed.familyDeductions?.totalCents ?: 0L
        if (credit > 0L) items.add(PayslipPdfItem(PayslipPdfCategory.TAX_CREDIT, CreditLabel, credit, false))
        items.add(PayslipPdfItem(PayslipPdfCategory.NET, NetLabel, parsed.totals.netCents, false))
        return PayslipPdfAnalysis(items, messages)
    }

    private fun category(item: PayslipItem): PayslipPdfCategory = when (item.category) {
        PayslipCategory.BASE_SALARY, PayslipCategory.INTEGRATIVE_INDEMNITY -> PayslipPdfCategory.BASE_PAY
        PayslipCategory.ACCESSORY_PAY, PayslipCategory.ECONOMIC_POSITION -> PayslipPdfCategory.ALLOWANCE
        PayslipCategory.THIRTEENTH, PayslipCategory.ARREARS, PayslipCategory.CURRENT_YEAR_DIFFERENCES -> PayslipPdfCategory.ARREARS
        PayslipCategory.PENSION_CONTRIBUTION,
        PayslipCategory.CREDIT_FUND,
        PayslipCategory.SEVERANCE_CONTRIBUTION,
        -> PayslipPdfCategory.SOCIAL_SECURITY
        PayslipCategory.PERSONAL_INCOME_TAX,
        PayslipCategory.TAX_RETURN_BALANCE,
        PayslipCategory.TAX_RETURN_FIRST_ADVANCE,
        PayslipCategory.TAX_RETURN_SECOND_ADVANCE,
        -> PayslipPdfCategory.IRPEF
        PayslipCategory.REGIONAL_SURTAX -> PayslipPdfCategory.REGIONAL_TAX
        PayslipCategory.MUNICIPAL_SURTAX_ADVANCE, PayslipCategory.MUNICIPAL_SURTAX_BALANCE -> PayslipPdfCategory.MUNICIPAL_TAX
        PayslipCategory.LOAN_ASSIGNMENT, PayslipCategory.UNION_FEE, PayslipCategory.SUPPLEMENTARY_PENSION -> PayslipPdfCategory.LOAN_OR_UNION
        PayslipCategory.UNCLASSIFIED ->
            if (item.column == AmountColumn.EARNING) PayslipPdfCategory.ALLOWANCE else PayslipPdfCategory.LOAN_OR_UNION
    }

    private const val TaxLabel = "IRPEF al netto delle detrazioni"
    private const val CreditLabel = "Detrazioni"
    private const val NetLabel = "Totale netto"
}
