package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.model.VaultDocument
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
    val fondoEsperoCents: Long = 0L,
    val fondoEsperoSavingCents: Long = 0L,
    val untraceableExcludedCents: Long = 0L,
)

data class SummerFundPlan(
    val monthlyEssentialCents: Long,
    val targetTwoMonthsCents: Long,
    val monthlySavingSuggestedCents: Long,
    val monthsUntilJuly: Int,
)

object Tax730Calculator {

    const val Tag730 = "#730"
    const val DefaultEssentialPercent = 70L
    const val DefaultReserveMonths = 2L
    const val Tag26 = "#730-26"
    const val Tag30 = "#730-30"
    const val TagCash = "#contanti"
    private const val MedicalFranchiseCents = 12_911L
    private const val RecoveryPercent = 19L
    private const val MortgageInterestCapCents = 400_000L
    private const val InsuranceCapCents = 53_000L
    private const val LongTermCareCapCents = 129_114L
    private val CashExemptHealthKeywords = listOf("farmac", "ticket", "ssn", "asl", "ospedal", "dispositiv")

    private val EligibleInsuranceKeywords = listOf("vita", "infortun", "morte", "invalidit", "autosufficienza")
    private val ExcludedInsuranceWords = listOf("rc", "rca", "auto", "moto", "casa", "abitazione", "furto", "incendio", "viaggio", "animali")

    private fun isLongTermCareInsurance(entry: BudgetEntry): Boolean =
        "autosufficienza" in "${entry.description} ${entry.notes}".lowercase()

    private fun isEligibleInsurance(entry: BudgetEntry): Boolean {
        val text = "${entry.description} ${entry.notes}".lowercase()
        if (ExcludedInsuranceWords.any { text.containsWord(it) }) return false
        return EligibleInsuranceKeywords.any { it in text }
    }

    fun isDeductible(entry: BudgetEntry): Boolean {
        if (entry.type != MovementType.EXPENSE) return false
        if (Tag730 in entry.notes.lowercase()) return true
        return when (entry.category) {
            BudgetCategory.HEALTH, BudgetCategory.EDUCATION -> true
            BudgetCategory.INSURANCE -> isEligibleInsurance(entry)
            else -> false
        }
    }

    fun isTraceableEligible(entry: BudgetEntry): Boolean {
        val lowerNotes = entry.notes.lowercase()
        if (TagCash !in lowerNotes) return true
        if (entry.category != BudgetCategory.HEALTH) return false
        val text = "${entry.description} $lowerNotes".lowercase()
        return CashExemptHealthKeywords.any { it in text }
    }

    fun summarize(
        entries: List<BudgetEntry>,
        plan: FamilyPlan,
        certificates: List<TaxCertificate>,
        taxYear: Int,
        payslips: List<Payslip> = emptyList(),
    ): Tax730Summary {
        val candidateEntries = entries.filter { it.date.year == taxYear && isDeductible(it) }
        val untraceableExcluded = candidateEntries.filterNot(::isTraceableEligible).sumOf { it.amountCents }
        val yearEntries = candidateEntries.filter(::isTraceableEligible)

        val medical = yearEntries.filter { it.category == BudgetCategory.HEALTH }.sumOf { it.amountCents }
        val medicalEligible = (medical - MedicalFranchiseCents).coerceAtLeast(0L)
        val education = yearEntries.filter { it.category == BudgetCategory.EDUCATION }.sumOf { it.amountCents }
        val insuranceEntries = yearEntries.filter { it.category == BudgetCategory.INSURANCE }
        val (longTermCare, ordinaryInsurance) = insuranceEntries.partition(::isLongTermCareInsurance)
        val insurance = ordinaryInsurance.sumOf { it.amountCents }.coerceAtMost(InsuranceCapCents) +
            longTermCare.sumOf { it.amountCents }.coerceAtMost(LongTermCareCapCents)
        val other = yearEntries
            .filter { it.category !in setOf(BudgetCategory.HEALTH, BudgetCategory.EDUCATION, BudgetCategory.INSURANCE) }
            .sumOf { it.amountCents }

        val mortgageInterest = plan.loans
            .filter { it.kind == LoanKind.MORTGAGE }
            .sumOf { loan ->
                val loanPlan = Debts.schedule(loan)
                val scheduledInYear = loanPlan.installments.filter { it.date.year == taxYear }
                val scheduled = scheduledInYear.sumOf { it.interestCents }
                when {
                    scheduledInYear.isNotEmpty() -> {
                        val firstMonth = scheduledInYear.first().date.monthValue
                        val alreadyPaidInYear = minOf(loan.paidCount.coerceAtLeast(0), (firstMonth - 1).coerceAtLeast(0))
                        scheduled + alreadyPaidInYear * scheduledInYear.first().interestCents
                    }
                    loanPlan.endsOn != null && taxYear > loanPlan.endsOn.year -> 0L
                    else -> {
                        val annualRate = loan.rateBps.toDouble() / 10_000.0
                        if (loan.residualCents > 0L) (loan.residualCents * annualRate).toLong().coerceAtLeast(0L) else 0L
                    }
                }
            }
            .coerceAtMost(MortgageInterestCapCents)

        val totalEligible = medicalEligible + education + insurance + other + mortgageInterest
        val certificate = certificates.firstOrNull { it.taxYear == taxYear }
        val fondoEspero = PayslipAuditor.totalFondoEsperoCents(payslips, taxYear)
            .coerceAtMost(FiscalRules.pensionFundDeductionCapCents(taxYear))
        val marginalIrpefPercent = FiscalRules.marginalRatePercent(certificate?.employmentIncomeCents ?: 0L, taxYear).toLong()
        val fondoEsperoSaving = (fondoEspero * marginalIrpefPercent) / 100L
        val otherEntries = yearEntries.filter { it.category !in setOf(BudgetCategory.HEALTH, BudgetCategory.EDUCATION, BudgetCategory.INSURANCE) }
        val taggedDonations26 = otherEntries.filter { Tag26 in it.notes.lowercase() }.sumOf { it.amountCents }
        val taggedDonations30 = otherEntries.filter { Tag30 in it.notes.lowercase() }.sumOf { it.amountCents }
        val higherRateBase = taggedDonations26 + taggedDonations30
        val recovery = ((totalEligible - higherRateBase).coerceAtLeast(0L) * RecoveryPercent) / 100L +
            (taggedDonations26 * 26L) / 100L + (taggedDonations30 * 30L) / 100L + fondoEsperoSaving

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
            fondoEsperoCents = fondoEspero,
            fondoEsperoSavingCents = fondoEsperoSaving,
            untraceableExcludedCents = untraceableExcluded,
        )
    }

    fun buildCafReport(
        summary: Tax730Summary,
        entries: List<BudgetEntry>,
        vaultDocuments: List<VaultDocument> = emptyList(),
    ): String {
        val sb = StringBuilder()
        sb.append("RIEPILOGO FISCALE 730 - ANNO ").append(summary.taxYear).append('\n')
        sb.append("========================================\n")
        sb.append("Spese sanitarie totali: ").append(euros(summary.medicalCents))
            .append(" (detraibili oltre franchigia 129,11 €: ").append(euros(summary.medicalEligibleCents)).append(")\n")
        if (summary.educationCents > 0L) sb.append("Istruzione: ").append(euros(summary.educationCents)).append('\n')
        if (summary.insuranceCents > 0L) sb.append("Assicurazioni (tetto 530 €): ").append(euros(summary.insuranceCents)).append('\n')
        if (summary.mortgageInterestCents > 0L) sb.append("Interessi mutuo: ").append(euros(summary.mortgageInterestCents)).append('\n')
        if (summary.otherDeductibleCents > 0L) sb.append("Altre detraibili (#730): ").append(euros(summary.otherDeductibleCents)).append('\n')
        if (summary.fondoEsperoCents > 0L) {
            sb.append("Fondo Espero deducibile: ").append(euros(summary.fondoEsperoCents))
                .append(" (risparmio IRPEF stimato: ").append(euros(summary.fondoEsperoSavingCents)).append(")\n")
        }
        if (summary.untraceableExcludedCents > 0L) {
            sb.append("Escluse per pagamento non tracciabile (#contanti): ").append(euros(summary.untraceableExcludedCents)).append('\n')
        }
        sb.append("Totale imponibile detraibile 19%: ").append(euros(summary.totalEligibleCents)).append('\n')
        sb.append("Recupero fiscale stimato complessivo: ").append(euros(summary.estimatedRecoveryCents)).append('\n')
        summary.certificate?.let { cu ->
            sb.append("\nCERTIFICAZIONE UNICA NOIPA ").append(cu.taxYear).append('\n')
            sb.append("- Reddito lavoro dipendente: ").append(euros(cu.employmentIncomeCents)).append('\n')
            sb.append("- Ritenute IRPEF: ").append(euros(cu.irpefWithheldCents)).append('\n')
        }
        val yearEntries = entries.filter { it.date.year == summary.taxYear && isDeductible(it) && isTraceableEligible(it) }
        if (yearEntries.isNotEmpty()) {
            sb.append("\nELENCO SPESE (").append(yearEntries.size).append(")\n")
            yearEntries.sortedBy { it.date }.forEach { e ->
                sb.append("- ").append(e.date).append(" | ").append(e.description).append(" | ").append(euros(e.amountCents)).append('\n')
            }
        }
        if (vaultDocuments.isNotEmpty()) {
            sb.append("\nRICEVUTE IN CASSAFORTE (").append(vaultDocuments.size).append(")\n")
            vaultDocuments.forEach { d -> sb.append("- ").append(d.title).append(" (").append(d.addedOn).append(")\n") }
        }
        return sb.toString()
    }

    private fun euros(cents: Long): String {
        val sign = if (cents < 0L) "-" else ""
        val absCents = kotlin.math.abs(cents)
        val whole = absCents / 100L
        val dec = absCents % 100L
        return "%s%d,%02d €".format(sign, whole, dec)
    }

    fun summerFund(
        history: List<MonthFlow>,
        today: LocalDate,
        essentialPercent: Long = DefaultEssentialPercent,
        reserveMonths: Long = DefaultReserveMonths,
    ): SummerFundPlan? {
        val activeMonths = history.filter { it.expenseCents > 0L }
        if (activeMonths.isEmpty()) return null
        val avgExpense = activeMonths.map { it.expenseCents }.average().toLong()
        val essential = (avgExpense * essentialPercent.coerceIn(1L, 100L)) / 100L
        val target = essential * reserveMonths.coerceIn(1L, 12L)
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
