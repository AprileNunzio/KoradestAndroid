package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Filed730Record
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.core.model.TaxCertificate
import java.time.LocalDate
import java.time.Period
import kotlin.math.abs

object FiscalAdvisorEngine {

    internal val SportKeywords = listOf("sport", "piscin", "palestr", "calcio", "danza", "nuoto", "basket", "volley", "tennis", "ginnastic")
    internal val NidoKeywords = listOf("nido", "asilo")
    internal val RecoverableCreditIds = setOf("credit_rpd_cia_arrears", "credit_unused_vacation")
    internal const val EducationMinAge = 3
    internal const val EducationMaxAge = 25
    internal const val RpdMonthlyEstimateCents = 19_450L
    internal const val CiaMonthlyEstimateCents = 7_500L

    fun analyze(
        payslips: List<Payslip>,
        certificates: List<TaxCertificate>,
        annualSalaries: List<AnnualSalary>,
        budgetEntries: List<BudgetEntry>,
        plan: FamilyPlan,
        absences: List<Absence>,
        person: FiscalPersonContext,
        today: LocalDate,
        requestedYear: Int? = null,
    ): FiscalAdvisoryReport {
        val dossier = plan.fiscalDossier
        val allYears = buildSet {
            add(today.year)
            add(today.year - 1)
            certificates.forEach { add(it.taxYear) }
            dossier.extraCus.forEach { add(it.taxYear) }
            dossier.filed730s.forEach { add(it.taxYear) }
            payslips.forEach { add(it.referenceMonth.year) }
            annualSalaries.forEach { add(it.year) }
            budgetEntries.forEach { add(it.date.year) }
        }.sortedDescending()

        val selectedYear = requestedYear?.takeIf { it in allYears }
            ?: certificates.maxOfOrNull { it.taxYear }
            ?: today.year

        val yearlyHistory = allYears.map { year ->
            buildYearSnapshot(
                year = year,
                payslips = payslips,
                certificates = certificates,
                annualSalaries = annualSalaries,
                budgetEntries = budgetEntries,
                plan = plan,
                person = person,
                today = today,
            )
        }

        val currentSnap = yearlyHistory.first { it.taxYear == selectedYear }
        val yearDeductions = computeYearDeductions(
            year = selectedYear,
            payslips = payslips,
            budgetEntries = budgetEntries,
            plan = plan,
            person = person,
            totalIncomeCents = currentSnap.totalIncomeCents,
            totalIrpefWithheldCents = currentSnap.totalIrpefWithheldCents,
            today = today,
        )

        val credits = buildCreditsOwed(
            year = selectedYear,
            snap = currentSnap,
            deductions = yearDeductions,
            payslips = payslips,
            certificates = certificates,
            plan = plan,
            absences = absences,
            person = person,
            today = today,
        )
        val debts = buildDebtsAndRisks(
            year = selectedYear,
            snap = currentSnap,
            deductions = yearDeductions,
            certificates = certificates,
            plan = plan,
            today = today,
        )
        val reliefs = buildReliefsAndBenefits(
            year = selectedYear,
            snap = currentSnap,
            deductions = yearDeductions,
            plan = plan,
            person = person,
            today = today,
        )

        val estimatedGrossForEspero = currentSnap.totalIncomeCents.takeIf { it > 0L }
            ?: annualSalaries.maxByOrNull { it.year }?.grossCents
            ?: certificates.filter { it.hasReadAmounts }.maxByOrNull { it.taxYear }?.employmentIncomeCents
            ?: 0L
        val esperoPayslipCents = PayslipAuditor.totalFondoEsperoCents(payslips, selectedYear)
            .takeIf { it > 0L }
            ?: PayslipAuditor.totalFondoEsperoCents(payslips, today.year)
        val contract = person.currentService?.contract ?: person.schoolProfile?.contractType
        val isFixedTerm = contract != null && contract != ContractType.PERMANENT
        val esperoSimulation = FondoEsperoSimulator.simulate(
            annualGrossCents = estimatedGrossForEspero,
            payslipEsperoAnnualCents = esperoPayslipCents,
            profile = dossier.espero,
            taxYear = selectedYear,
            isFixedTerm = isFixedTerm,
        )

        val verdict = when {
            currentSnap.totalIncomeCents <= 0L && yearDeductions.totalRecoveryCents <= 0L -> AdvisorVerdict.NEEDS_DATA
            currentSnap.estimated730OutcomeCents <= -5_000L -> AdvisorVerdict.DEBT_RISK
            currentSnap.estimated730OutcomeCents >= 5_000L -> AdvisorVerdict.CREDIT_LIKELY
            else -> AdvisorVerdict.BALANCED
        }

        val potentialExtraRights = credits
            .filter { it.id in RecoverableCreditIds }
            .sumOf { it.amountCents ?: 0L }

        return FiscalAdvisoryReport(
            selectedYear = selectedYear,
            availableYears = allYears,
            verdict = verdict,
            estimated730OutcomeCents = currentSnap.estimated730OutcomeCents,
            potentialExtraRightsCents = potentialExtraRights,
            totalDeductionsRecoveryCents = yearDeductions.cappedRecoveryCents,
            medicalSpentCents = yearDeductions.medicalSpentCents,
            medicalFranchiseRemainingCents = yearDeductions.medicalFranchiseRemainingCents,
            hasLaw104Exemption = yearDeductions.hasLaw104Exemption,
            creditsOwedToUser = credits,
            debtsAndRisks = debts,
            reliefsAndBenefits = reliefs,
            deductionLines = yearDeductions.lines,
            yearlyHistory = yearlyHistory,
            esperoSimulation = esperoSimulation,
            guides = buildGuides(),
        )
    }

    internal fun withoutEmployeeContributions(grossCents: Long): Long =
        grossCents * (10_000L - GrossNetCalculator.DefaultSocialBasisPoints) / 10_000L

    internal fun euros(cents: Long): String {
        val negative = cents < 0L
        val absCents = abs(cents)
        val whole = absCents / 100L
        val decimals = absCents % 100L
        val grouped = whole.toString().reversed().chunked(3).joinToString(".").reversed()
        val sign = if (negative) "−" else ""
        return "$sign$grouped,${decimals.toString().padStart(2, '0')} €"
    }
}
