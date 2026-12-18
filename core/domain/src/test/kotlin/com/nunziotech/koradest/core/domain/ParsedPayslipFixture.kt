package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.payslip.AmountColumn
import com.nunziotech.koradest.core.payslip.FamilyDeductions
import com.nunziotech.koradest.core.payslip.ParsedPayslip
import com.nunziotech.koradest.core.payslip.PayslipCategory
import com.nunziotech.koradest.core.payslip.PayslipHeader
import com.nunziotech.koradest.core.payslip.PayslipItem
import com.nunziotech.koradest.core.payslip.PayslipProgressives
import com.nunziotech.koradest.core.payslip.PayslipSection
import com.nunziotech.koradest.core.payslip.PayslipSubtotals
import com.nunziotech.koradest.core.payslip.PayslipTotals
import com.nunziotech.koradest.core.payslip.Reliability
import com.nunziotech.koradest.core.payslip.SeveranceRegime
import java.time.YearMonth

internal object ParsedPayslipFixture {

    fun parsed(reliability: Reliability = Reliability.HIGH, net: Long = 120_500L): ParsedPayslip {
        val items = listOf(
            item(PayslipSection.EARNINGS, "KA43", "STIPENDIO TABELLARE", PayslipCategory.BASE_SALARY, AmountColumn.EARNING, 150_000L),
            item(PayslipSection.EARNINGS, "674/A1B", "COMPENSO INDIVIDUALE ACCESSORIO", PayslipCategory.ACCESSORY_PAY, AmountColumn.EARNING, 10_000L),
            item(PayslipSection.EARNINGS, "800/103", "DIFFERENZE ANNO CORRENTE", PayslipCategory.CURRENT_YEAR_DIFFERENCES, AmountColumn.DEDUCTION, 500L),
            item(PayslipSection.SOCIAL_SECURITY, null, "INPDAP", PayslipCategory.PENSION_CONTRIBUTION, AmountColumn.DEDUCTION, 14_000L),
            item(PayslipSection.TAX, null, "IRPEF ad aliquota progressiva", PayslipCategory.PERSONAL_INCOME_TAX, AmountColumn.DEDUCTION, 30_000L),
            item(PayslipSection.OTHER_DEDUCTIONS, "800/XF8", "CESSIONE", PayslipCategory.LOAN_ASSIGNMENT, AmountColumn.DEDUCTION, 20_000L),
        )
        val earnings = 160_000L
        val deductions = 500L + 14_000L + 20_000L + 5_000L
        return ParsedPayslip(
            header = PayslipHeader(YearMonth.of(2026, 11), "ID1", "MIM", "ASSISTENTI", "Tempo indeterminato", "KA43", SeveranceRegime.TFR, "INPDAP", null),
            familyDeductions = FamilyDeductions(25_000L, 0L, 0L, 0L, 25_000L),
            items = items,
            subtotals = PayslipSubtotals(14_000L, 25_000L, 5_000L),
            totals = PayslipTotals(earnings, deductions, net, null),
            progressives = PayslipProgressives(null, null, null, null, null, null),
            checks = emptyList(),
            reliability = reliability,
        )
    }

    private fun item(
        section: PayslipSection,
        code: String?,
        description: String,
        category: PayslipCategory,
        column: AmountColumn,
        amount: Long,
    ) = PayslipItem(section, null, code, description, category, column, amount)
}
