package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip

data class YearBreakdown(
    val year: Int,
    val payslipCount: Int,
    val grossCents: Long,
    val netCents: Long,
    val deductionsCents: Long,
    val topDeductions: List<Pair<String, Long>>,
)

object PayslipAnalytics {
    fun years(payslips: List<Payslip>): List<Int> =
        payslips.map { it.referenceMonth.year }.distinct().sortedDescending()

    fun breakdown(payslips: List<Payslip>, year: Int): YearBreakdown {
        val selected = payslips.filter { it.referenceMonth.year == year }
        val deductions = selected.flatMap { it.deductions }
            .groupBy { it.description }
            .mapValues { (_, lines) -> lines.sumOf { it.amountCents } }
            .toList().sortedByDescending { it.second }.take(TopDeductionCount)
        return YearBreakdown(
            year = year,
            payslipCount = selected.size,
            grossCents = selected.sumOf { it.grossCents },
            netCents = selected.sumOf { it.netCents },
            deductionsCents = selected.sumOf { it.deductionsCents },
            topDeductions = deductions,
        )
    }

    private const val TopDeductionCount = 5
}
