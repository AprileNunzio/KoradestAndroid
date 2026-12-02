package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.TaxCertificate
import java.time.LocalDate
import java.time.YearMonth

data class Tax730Summary(
    val taxYear: Int,
    val medicalCents: Long,
    val medicalEligibleCents: Long,
    val educationCents: Long,
    val insuranceCents: Long,
    val otherDeductibleCents: Long,
    val mortgageInterestCents: Long,
    val totalEligibleCents: Long,
    val estimatedRecoveryCents: Long,
    val itemCount: Int,
    val certificate: TaxCertificate?,
)

data class SummerFundPlan(
    val monthlyEssentialCents: Long,
    val targetTwoMonthsCents: Long,
    val monthlySavingSuggestedCents: Long,
    val monthsUntilJuly: Int,
)

object Tax730Calculator {

    const val Tag730 = "#730"
    private const val MedicalFranchiseCents = 12_911L
    private const val RecoveryPercent = 19L
    private const val MortgageInterestCapCents = 400_000L

    fun isDeductible(entry: BudgetEntry): Boolean =
        entry.type == MovementType.EXPENSE && (
            Tag730 in entry.notes.lowercase() ||
                entry.category in setOf(BudgetCategory.HEALTH, BudgetCategory.EDUCATION, BudgetCategory.INSURANCE)
            )

    fun summarize(
        entries: List<BudgetEntry>,
        plan: FamilyPlan,
        certificates: List<TaxCertificate>,
        taxYear: Int,
    ): Tax730Summary {
        val yearEntries = entries.filter { it.date.year == taxYear && isDeductible(it) }
        val medical = yearEntries.filter { it.category == BudgetCategory.HEALTH }.sumOf { it.amountCents }
        val medicalEligible = (medical - MedicalFranchiseCents).coerceAtLeast(0L)
        val education = yearEntries.filter { it.category == BudgetCategory.EDUCATION }.sumOf { it.amountCents }
        val insurance = yearEntries.filter { it.category == BudgetCategory.INSURANCE }.sumOf { it.amountCents }
        val other = yearEntries
            .filter { it.category !in setOf(BudgetCategory.HEALTH, BudgetCategory.EDUCATION, BudgetCategory.INSURANCE) }
            .sumOf { it.amountCents }
        val mortgageInterest = plan.loans
            .filter { it.kind == LoanKind.MORTGAGE }
            .sumOf { loan ->
                val annualRate = loan.rateBps.toDouble() / 10_000.0
                (loan.residualCents * annualRate).toLong().coerceAtLeast(0L)
            }
            .coerceAtMost(MortgageInterestCapCents)

        val totalEligible = medicalEligible + education + insurance + other + mortgageInterest
        val recovery = (totalEligible * RecoveryPercent) / 100L
        val certificate = certificates.firstOrNull { it.taxYear == taxYear }

        return Tax730Summary(
            taxYear = taxYear,
            medicalCents = medical,
            medicalEligibleCents = medicalEligible,
            educationCents = education,
            insuranceCents = insurance,
            otherDeductibleCents = other,
            mortgageInterestCents = mortgageInterest,
            totalEligibleCents = totalEligible,
            estimatedRecoveryCents = recovery,
            itemCount = yearEntries.size,
            certificate = certificate,
        )
    }

    fun summerFund(history: List<MonthFlow>, today: LocalDate): SummerFundPlan? {
        val activeMonths = history.filter { it.expenseCents > 0L }
        if (activeMonths.isEmpty()) return null
        val avgExpense = activeMonths.map { it.expenseCents }.average().toLong()
        val essential = (avgExpense * 70L) / 100L
        val target = essential * 2L
        val nextJuly = if (today.monthValue < 7) YearMonth.of(today.year, 7) else YearMonth.of(today.year + 1, 7)
        val nowMonth = YearMonth.from(today)
        val months = ((nextJuly.year - nowMonth.year) * 12 + (nextJuly.monthValue - nowMonth.monthValue)).coerceAtLeast(1)
        val suggested = (target + months - 1) / months
        return SummerFundPlan(
            monthlyEssentialCents = essential,
            targetTwoMonthsCents = target,
            monthlySavingSuggestedCents = suggested,
            monthsUntilJuly = months,
        )
    }
}
