package com.nunziotech.koradest.core.payslip

import java.time.LocalDate
import java.time.YearMonth

enum class SeveranceRegime { TFR, TFS, UNKNOWN }

enum class PayslipSection { EARNINGS, SOCIAL_SECURITY, TAX, OTHER_DEDUCTIONS, ADJUSTMENTS }

enum class AmountColumn { EARNING, DEDUCTION }

enum class Reliability { HIGH, MEDIUM, LOW }

enum class PayslipCategory {
    BASE_SALARY,
    INTEGRATIVE_INDEMNITY,
    ACCESSORY_PAY,
    ECONOMIC_POSITION,
    THIRTEENTH,
    ARREARS,
    CURRENT_YEAR_DIFFERENCES,
    PENSION_CONTRIBUTION,
    CREDIT_FUND,
    SEVERANCE_CONTRIBUTION,
    PERSONAL_INCOME_TAX,
    REGIONAL_SURTAX,
    MUNICIPAL_SURTAX_ADVANCE,
    MUNICIPAL_SURTAX_BALANCE,
    TAX_RETURN_BALANCE,
    TAX_RETURN_FIRST_ADVANCE,
    TAX_RETURN_SECOND_ADVANCE,
    LOAN_ASSIGNMENT,
    UNION_FEE,
    SUPPLEMENTARY_PENSION,
    UNCLASSIFIED,
}

data class PayslipHeader(
    val period: YearMonth?,
    val payslipId: String?,
    val administration: String?,
    val classification: String?,
    val contractType: String?,
    val qualification: String?,
    val severanceRegime: SeveranceRegime,
    val pensionFund: String?,
    val payableOn: LocalDate?,
)

data class FamilyDeductions(
    val workerCents: Long,
    val spouseCents: Long,
    val childrenCents: Long,
    val otherDependentsCents: Long,
    val totalCents: Long,
)

data class PayslipItem(
    val section: PayslipSection,
    val group: String?,
    val code: String?,
    val description: String,
    val category: PayslipCategory,
    val column: AmountColumn,
    val amountCents: Long,
    val baseCents: Long? = null,
    val rateBasisPoints: Int? = null,
    val rateOnPercent: Int? = null,
    val dueLabel: String? = null,
)

data class PayslipTotals(
    val earningsCents: Long,
    val deductionsCents: Long,
    val netCents: Long,
    val cessionableFifthCents: Long?,
)

data class PayslipProgressives(
    val taxableCurrentYearCents: Long?,
    val taxCurrentYearCents: Long?,
    val taxablePreviousYearCents: Long?,
    val taxPreviousYearCents: Long?,
    val maximumRateBasisPoints: Int?,
    val averageRateBasisPoints: Int?,
)

data class PayslipSubtotals(
    val socialSecurityCents: Long?,
    val taxDeductionsCents: Long?,
    val taxNetCents: Long?,
)

data class PayslipCheck(
    val id: String,
    val critical: Boolean,
    val passed: Boolean,
    val expectedCents: Long?,
    val actualCents: Long?,
)

data class ParsedPayslip(
    val header: PayslipHeader,
    val familyDeductions: FamilyDeductions?,
    val items: List<PayslipItem>,
    val subtotals: PayslipSubtotals,
    val totals: PayslipTotals,
    val progressives: PayslipProgressives,
    val checks: List<PayslipCheck>,
    val reliability: Reliability,
)
