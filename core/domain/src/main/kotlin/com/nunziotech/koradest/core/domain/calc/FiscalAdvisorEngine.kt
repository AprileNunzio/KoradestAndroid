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

enum class AdvisorSeverity { POSITIVE, INFO, WARNING, CRITICAL }

enum class AdvisorVerdict { CREDIT_LIKELY, BALANCED, DEBT_RISK, NEEDS_DATA }

data class AdvisorDependent(
    val birthDate: LocalDate?,
    val isSpouse: Boolean,
    val isChild: Boolean,
    val taxDependent: Boolean,
    val hasLaw104: Boolean,
)

data class FiscalPersonContext(
    val birthDate: LocalDate? = null,
    val personalLaw104: Boolean = false,
    val dependents: List<AdvisorDependent> = emptyList(),
    val schoolProfile: SchoolProfile? = null,
    val currentService: CurrentService? = null,
    val serviceIntervals: List<ClosedRange<LocalDate>> = emptyList(),
) {
    fun ageAt(date: LocalDate): Int? = birthDate?.let { Period.between(it, date).years.coerceAtLeast(0) }
}

data class AdvisorFinding(
    val id: String,
    val title: String,
    val summary: String,
    val actionHint: String,
    val legalReference: String,
    val amountCents: Long? = null,
    val severity: AdvisorSeverity = AdvisorSeverity.INFO,
)

data class DeductionLine(
    val id: String,
    val label: String,
    val spentCents: Long,
    val eligibleCents: Long,
    val estimatedRecoveryCents: Long,
    val note: String,
    val legalReference: String,
)

data class YearlyTaxSnapshot(
    val taxYear: Int,
    val cuCount: Int,
    val noipaIncomeCents: Long,
    val extraIncomeCents: Long,
    val totalIncomeCents: Long,
    val totalIrpefWithheldCents: Long,
    val estimatedIrpefDueCents: Long,
    val effectiveTaxRatePercent: Double,
    val total730RecoveryCents: Long,
    val estimated730OutcomeCents: Long,
    val filed730: Filed730Record?,
    val fondoEsperoCents: Long,
    val severanceCents: Long,
    val payslipNetTotalCents: Long,
    val payslipCount: Int,
    val multiCuRisk: Boolean,
    val payslipVsCuMismatch: Boolean,
)

data class AdvisorGuide(
    val id: String,
    val title: String,
    val subtitle: String,
    val legalReference: String,
    val bullets: List<String>,
)

data class FiscalAdvisoryReport(
    val selectedYear: Int,
    val availableYears: List<Int>,
    val verdict: AdvisorVerdict,
    val estimated730OutcomeCents: Long,
    val potentialExtraRightsCents: Long,
    val totalDeductionsRecoveryCents: Long,
    val medicalSpentCents: Long,
    val medicalFranchiseRemainingCents: Long,
    val hasLaw104Exemption: Boolean,
    val creditsOwedToUser: List<AdvisorFinding>,
    val debtsAndRisks: List<AdvisorFinding>,
    val reliefsAndBenefits: List<AdvisorFinding>,
    val deductionLines: List<DeductionLine>,
    val yearlyHistory: List<YearlyTaxSnapshot>,
    val esperoSimulation: EsperoSimulationResult,
    val guides: List<AdvisorGuide>,
)

object FiscalAdvisorEngine {

    private val SportKeywords = listOf("sport", "piscin", "palestr", "calcio", "danza", "nuoto", "basket", "volley", "tennis", "ginnastic")
    private val NidoKeywords = listOf("nido", "asilo")
    private val RecoverableCreditIds = setOf("credit_rpd_cia_arrears", "credit_unused_vacation")
    private const val EducationMinAge = 3
    private const val EducationMaxAge = 25
    private const val RpdMonthlyEstimateCents = 19_450L
    private const val CiaMonthlyEstimateCents = 7_500L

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

    private data class YearDeductionComputation(
        val lines: List<DeductionLine>,
        val medicalSpentCents: Long,
        val medicalFranchiseRemainingCents: Long,
        val hasLaw104Exemption: Boolean,
        val untraceableCashCents: Long,
        val totalRecoveryCents: Long,
        val cappedRecoveryCents: Long,
        val incapienzaLostCents: Long,
        val esperoAnnualCents: Long,
        val rentAnnualCents: Long,
        val rentDeductionCents: Long,
        val dependentDeductionCents: Long,
        val nidoSpentCents: Long,
    )

    private fun computeYearDeductions(
        year: Int,
        payslips: List<Payslip>,
        budgetEntries: List<BudgetEntry>,
        plan: FamilyPlan,
        person: FiscalPersonContext,
        totalIncomeCents: Long,
        totalIrpefWithheldCents: Long,
        today: LocalDate,
    ): YearDeductionComputation {
        val yearExpenses = budgetEntries.filter { it.date.year == year && it.type == MovementType.EXPENSE }
        val untraceableCash = yearExpenses
            .filter { Tax730Calculator.isDeductible(it) && !Tax730Calculator.isTraceableEligible(it) }
            .sumOf { it.amountCents }
        val traceableExpenses = yearExpenses.filter { Tax730Calculator.isTraceableEligible(it) }

        val has104 = person.personalLaw104 || person.dependents.any { it.hasLaw104 }
        val lines = mutableListOf<DeductionLine>()

        val medicalSpent = traceableExpenses.filter { it.category == BudgetCategory.HEALTH }.sumOf { it.amountCents }
        val medicalEligible = if (has104) medicalSpent else (medicalSpent - FiscalRules.MedicalFranchiseCents).coerceAtLeast(0L)
        val medicalRecovery = (medicalEligible * 19L) / 100L
        val franchiseRemaining = if (has104) 0L else (FiscalRules.MedicalFranchiseCents - medicalSpent).coerceAtLeast(0L)
        if (medicalSpent > 0L) {
            lines += DeductionLine(
                id = "ded_medical",
                label = "Spese mediche e farmaci",
                spentCents = medicalSpent,
                eligibleCents = medicalEligible,
                estimatedRecoveryCents = medicalRecovery,
                note = if (has104) {
                    "Con Legge 104 le spese mediche specifiche per disabili sono deducibili dal reddito (art. 10 TUIR) e senza franchigia: l'importo mostrato è una stima prudente al 19%, da confermare con il CAF."
                } else if (franchiseRemaining > 0L) {
                    "Mancano ${euros(franchiseRemaining)} per superare la franchigia di 129,11 €."
                } else {
                    "Franchigia 129,11 € superata: recuperi il 19% sull'eccedenza."
                },
                legalReference = "Art. 15 c.1 lett. c TUIR",
            )
        }

        val base730 = Tax730Calculator.summarize(budgetEntries, plan, emptyList(), year, payslips)
        if (base730.mortgageInterestCents > 0L) {
            val rec = (base730.mortgageInterestCents * 19L) / 100L
            lines += DeductionLine(
                id = "ded_mortgage",
                label = "Interessi mutuo prima casa",
                spentCents = base730.mortgageInterestCents,
                eligibleCents = base730.mortgageInterestCents,
                estimatedRecoveryCents = rec,
                note = "19% fino al tetto annuo di 4.000 € (max 760 €).",
                legalReference = "Art. 15 c.1 lett. b TUIR",
            )
        }

        val annualRent = plan.leases.sumOf { it.rentCents * 12L }
        val rentDeduction = FiscalRules.rentDeductionCents(
            taxableIncomeCents = totalIncomeCents,
            annualRentCents = annualRent,
            rentType = plan.fiscalDossier.rentType,
            userAge = person.ageAt(today),
        )
        if (annualRent > 0L) {
            lines += DeductionLine(
                id = "ded_rent",
                label = "Detrazione canone di affitto",
                spentCents = annualRent,
                eligibleCents = annualRent,
                estimatedRecoveryCents = rentDeduction,
                note = if (rentDeduction > 0L) {
                    "Detrazione forfettaria in base a reddito e tipologia contratto."
                } else {
                    "Reddito oltre la soglia art. 16 TUIR (30.987,41 €) per la detrazione affitto."
                },
                legalReference = "Art. 16 TUIR",
            )
        }

        val educationSpent = traceableExpenses.filter { it.category == BudgetCategory.EDUCATION }.sumOf { it.amountCents }
        val schoolAgeChildren = person.dependents.filter { it.isChild }.mapNotNull { dep ->
            dep.birthDate?.let { Period.between(it, LocalDate.of(year, 12, 31)).years }
        }.count { it in EducationMinAge..EducationMaxAge }
        val childrenCount = (if (schoolAgeChildren > 0) schoolAgeChildren else person.dependents.count { it.isChild }).coerceAtLeast(1)
        val educationCap = FiscalRules.educationCapPerChildCents(year) * childrenCount
        val educationEligible = educationSpent.coerceAtMost(educationCap)
        val educationRecovery = (educationEligible * 19L) / 100L
        val nidoSpent = traceableExpenses
            .filter { e -> NidoKeywords.any { it in "${e.description} ${e.notes}".lowercase() } }
            .sumOf { it.amountCents }
        if (educationSpent > 0L) {
            lines += DeductionLine(
                id = "ded_education",
                label = "Spese scolastiche e istruzione",
                spentCents = educationSpent,
                eligibleCents = educationEligible,
                estimatedRecoveryCents = educationRecovery,
                note = "19% entro il tetto di ${euros(FiscalRules.educationCapPerChildCents(year))}/figlio (anno $year).",
                legalReference = "Art. 15 c.1 lett. e-bis TUIR / L. 207/2024",
            )
        }

        val transportSpent = traceableExpenses.filter { it.category == BudgetCategory.TRANSPORT }.sumOf { it.amountCents }
        val transportEligible = transportSpent.coerceAtMost(FiscalRules.TransportCapCents)
        val transportRecovery = (transportEligible * 19L) / 100L
        if (transportSpent > 0L) {
            lines += DeductionLine(
                id = "ded_transport",
                label = "Abbonamenti trasporto pubblico",
                spentCents = transportSpent,
                eligibleCents = transportEligible,
                estimatedRecoveryCents = transportRecovery,
                note = "19% fino a 250 €/anno (max 47,50 €) su abbonamenti tracciabili.",
                legalReference = "Art. 15 c.1 lett. i-decies TUIR",
            )
        }

        val children5To18 = person.dependents.count { dep ->
            dep.isChild && dep.birthDate?.let { Period.between(it, today).years in 5..18 } == true
        }
        val sportSpent = traceableExpenses
            .filter { e ->
                e.category == BudgetCategory.CHILDREN &&
                    SportKeywords.any { it in "${e.description} ${e.notes}".lowercase() }
            }
            .sumOf { it.amountCents }
        val sportCap = FiscalRules.ChildSportCapPerChildCents * children5To18.coerceAtLeast(1)
        val sportEligible = sportSpent.coerceAtMost(sportCap)
        val sportRecovery = (sportEligible * 19L) / 100L
        if (sportSpent > 0L) {
            lines += DeductionLine(
                id = "ded_sport",
                label = "Attività sportiva figli (5–18 anni)",
                spentCents = sportSpent,
                eligibleCents = sportEligible,
                estimatedRecoveryCents = sportRecovery,
                note = "19% fino a 210 € per figlio con pagamento tracciabile.",
                legalReference = "Art. 15 c.1 lett. i-quinquies TUIR",
            )
        }

        val insuranceSpent = traceableExpenses.filter { it.category == BudgetCategory.INSURANCE }.sumOf { it.amountCents }
        val insuranceEligible = insuranceSpent.coerceAtMost(FiscalRules.InsuranceCapCents)
        val insuranceRecovery = (insuranceEligible * 19L) / 100L
        if (insuranceSpent > 0L) {
            lines += DeductionLine(
                id = "ded_insurance",
                label = "Assicurazioni vita / infortuni",
                spentCents = insuranceSpent,
                eligibleCents = insuranceEligible,
                estimatedRecoveryCents = insuranceRecovery,
                note = "19% fino a 530 €/anno (750 € per disabilità grave).",
                legalReference = "Art. 15 c.1 lett. f TUIR",
            )
        }

        val vetSpent = traceableExpenses.filter { it.category == BudgetCategory.PETS }.sumOf { it.amountCents }
        val vetEligible = (vetSpent.coerceAtMost(FiscalRules.VeterinaryCapCents) - FiscalRules.VeterinaryFranchiseCents).coerceAtLeast(0L)
        val vetRecovery = (vetEligible * 19L) / 100L
        if (vetSpent > 0L) {
            lines += DeductionLine(
                id = "ded_vet",
                label = "Spese veterinarie",
                spentCents = vetSpent,
                eligibleCents = vetEligible,
                estimatedRecoveryCents = vetRecovery,
                note = "19% sulla parte tra 129,11 € e 550 €.",
                legalReference = "Art. 15 c.1 lett. c-bis TUIR",
            )
        }

        if (base730.otherDeductibleCents > 0L) {
            val rec = (base730.otherDeductibleCents * 19L) / 100L
            lines += DeductionLine(
                id = "ded_other",
                label = "Altre spese detraibili (#730)",
                spentCents = base730.otherDeductibleCents,
                eligibleCents = base730.otherDeductibleCents,
                estimatedRecoveryCents = rec,
                note = "Spese contrassegnate con #730 nel Bilancio.",
                legalReference = "Art. 15 TUIR",
            )
        }

        val esperoAnnual = PayslipAuditor.totalFondoEsperoCents(payslips, year)
            .coerceAtMost(FiscalRules.pensionFundDeductionCapCents(year))
        val marginalRate = FiscalRules.marginalRatePercent(totalIncomeCents, year)
        val esperoSaving = (esperoAnnual * marginalRate) / 100L
        if (esperoAnnual > 0L) {
            lines += DeductionLine(
                id = "ded_espero",
                label = "Contributi Fondo Espero (deduzione)",
                spentCents = esperoAnnual,
                eligibleCents = esperoAnnual,
                estimatedRecoveryCents = esperoSaving,
                note = "Deducibile fino a ${euros(FiscalRules.pensionFundDeductionCapCents(year))}/anno: risparmio IRPEF al $marginalRate%.",
                legalReference = "Art. 8 c.4 D.Lgs. 252/2005",
            )
        }

        val hasDependentSpouse = person.dependents.any { it.isSpouse && it.taxDependent }
        val childrenOver21 = person.dependents.count { dep ->
            dep.isChild && dep.taxDependent && dep.birthDate?.let {
                FiscalRules.childDeductionEligible(Period.between(it, LocalDate.of(year, 12, 31)).years, year, dep.hasLaw104)
            } == true
        }
        val spouseDed = if (hasDependentSpouse) FiscalRules.spouseDeductionCents(totalIncomeCents) else 0L
        val childOver21Ded = FiscalRules.childOver21DeductionCents(totalIncomeCents, childrenOver21)
        val dependentDed = spouseDed + childOver21Ded

        val totalRecovery = lines.sumOf { it.estimatedRecoveryCents }
        val cappedRecovery = if (totalIrpefWithheldCents > 0L) {
            totalRecovery.coerceAtMost(totalIrpefWithheldCents)
        } else {
            totalRecovery
        }
        val incapienzaLost = (totalRecovery - cappedRecovery).coerceAtLeast(0L)

        return YearDeductionComputation(
            lines = lines,
            medicalSpentCents = medicalSpent,
            medicalFranchiseRemainingCents = franchiseRemaining,
            hasLaw104Exemption = has104,
            untraceableCashCents = untraceableCash,
            totalRecoveryCents = totalRecovery,
            cappedRecoveryCents = cappedRecovery,
            incapienzaLostCents = incapienzaLost,
            esperoAnnualCents = esperoAnnual,
            rentAnnualCents = annualRent,
            rentDeductionCents = rentDeduction,
            dependentDeductionCents = dependentDed,
            nidoSpentCents = nidoSpent,
        )
    }

    private fun buildYearSnapshot(
        year: Int,
        payslips: List<Payslip>,
        certificates: List<TaxCertificate>,
        annualSalaries: List<AnnualSalary>,
        budgetEntries: List<BudgetEntry>,
        plan: FamilyPlan,
        person: FiscalPersonContext,
        today: LocalDate,
    ): YearlyTaxSnapshot {
        val noipaCu = certificates.firstOrNull { it.taxYear == year && it.hasReadAmounts }
        val extraCus = plan.fiscalDossier.extraCus.filter { it.taxYear == year }
        val yearPayslips = payslips.filter { it.referenceMonth.year == year }
        val annualSalary = annualSalaries.firstOrNull { it.year == year }

        val noipaIncome = noipaCu?.employmentIncomeCents
            ?: annualSalary?.grossCents?.let { withoutEmployeeContributions(it) }
            ?: withoutEmployeeContributions(yearPayslips.sumOf { it.grossCents })
        val extraIncome = extraCus.sumOf { it.employmentIncomeCents }
        val totalIncome = noipaIncome + extraIncome

        val cuCount = (if (noipaCu != null || noipaIncome > 0L) 1 else 0) + extraCus.size
        val totalIrpefWithheld = (noipaCu?.irpefWithheldCents ?: 0L) + extraCus.sumOf { it.irpefWithheldCents }
        val totalIntegrativeReceived = (noipaCu?.integrativeTreatmentCents ?: 0L) +
            extraCus.sumOf { it.integrativeTreatmentCents }

        val deductions = computeYearDeductions(
            year = year,
            payslips = payslips,
            budgetEntries = budgetEntries,
            plan = plan,
            person = person,
            totalIncomeCents = totalIncome,
            totalIrpefWithheldCents = totalIrpefWithheld,
            today = today,
        )

        val fixedTerm = person.currentService?.contract != null &&
            person.currentService.contract != ContractType.PERMANENT
        val grossIrpef = FiscalRules.grossIrpefCents(
            taxableIncomeCents = (totalIncome - deductions.esperoAnnualCents).coerceAtLeast(0L),
            taxYear = year,
        )
        val workDays = WorkDaysEstimator.estimate(
            year = year,
            permanent = person.currentService?.contract == ContractType.PERMANENT,
            payslipMonths = yearPayslips.map { it.referenceMonth }.toSet(),
            serviceStart = person.currentService?.start,
            serviceEnd = person.currentService?.end,
            extraIntervals = person.serviceIntervals,
        )
        val empDeduction = FiscalRules.employmentDeductionCents(totalIncome, workDays, fixedTerm)
        val cuneo2025Ded = FiscalRules.cuneo2025AdditionalDeductionCents(totalIncome, year)
        val irpefAfterStandard = (grossIrpef - empDeduction - cuneo2025Ded - deductions.dependentDeductionCents)
            .coerceAtLeast(0L)
        val expectedIrpefNet = (irpefAfterStandard - (deductions.totalRecoveryCents - ((deductions.esperoAnnualCents * FiscalRules.marginalRatePercent(totalIncome, year)) / 100L)))
            .coerceAtLeast(0L)

        val integrativeEntitled = FiscalRules.integrativeTreatmentEntitlementCents(
            taxableIncomeCents = totalIncome,
            grossIrpefCents = grossIrpef,
            employmentDeductionCents = empDeduction,
            eligibleOtherDeductionsCents = deductions.totalRecoveryCents,
        )
        val integrativeDelta = integrativeEntitled - totalIntegrativeReceived

        val estimatedOutcome = if (totalIrpefWithheld > 0L) {
            (totalIrpefWithheld - expectedIrpefNet) + integrativeDelta
        } else {
            deductions.totalRecoveryCents
        }

        val effectiveRate = if (totalIncome > 0L && totalIrpefWithheld > 0L) {
            (totalIrpefWithheld.toDouble() / totalIncome.toDouble()) * 100.0
        } else {
            0.0
        }

        val payslipNetTotal = yearPayslips.sumOf { it.netCents }
        val payslipGrossTotal = yearPayslips.sumOf { it.grossCents }
        val mismatch = noipaCu != null && yearPayslips.size >= 10 && payslipGrossTotal > 0L &&
            abs(payslipGrossTotal - noipaCu.employmentIncomeCents) > (noipaCu.employmentIncomeCents * 15L / 100L)

        return YearlyTaxSnapshot(
            taxYear = year,
            cuCount = cuCount,
            noipaIncomeCents = noipaIncome,
            extraIncomeCents = extraIncome,
            totalIncomeCents = totalIncome,
            totalIrpefWithheldCents = totalIrpefWithheld,
            estimatedIrpefDueCents = expectedIrpefNet,
            effectiveTaxRatePercent = effectiveRate,
            total730RecoveryCents = deductions.cappedRecoveryCents,
            estimated730OutcomeCents = estimatedOutcome,
            filed730 = plan.fiscalDossier.filed730s.firstOrNull { it.taxYear == year },
            fondoEsperoCents = deductions.esperoAnnualCents,
            severanceCents = noipaCu?.severanceCents ?: 0L,
            payslipNetTotalCents = payslipNetTotal,
            payslipCount = yearPayslips.size,
            multiCuRisk = cuCount >= 2 && totalIncome > 1_500_000L,
            payslipVsCuMismatch = mismatch,
        )
    }

    private fun buildCreditsOwed(
        year: Int,
        snap: YearlyTaxSnapshot,
        deductions: YearDeductionComputation,
        payslips: List<Payslip>,
        certificates: List<TaxCertificate>,
        plan: FamilyPlan,
        absences: List<Absence>,
        person: FiscalPersonContext,
        today: LocalDate,
    ): List<AdvisorFinding> = buildList {
        if (snap.estimated730OutcomeCents >= 5_000L) {
            add(
                AdvisorFinding(
                    id = "credit_730_refund",
                    title = "Rimborso 730 stimato a tuo favore",
                    summary = "Incrociando CU, ritenute IRPEF e spese detraibili dell'anno $year risulta un credito stimato di ${euros(snap.estimated730OutcomeCents)}.",
                    actionHint = "Presenta il 730 (precompilato Agenzia delle Entrate o CAF) tra maggio e settembre per ricevere il rimborso direttamente in busta paga NoiPA.",
                    legalReference = "Art. 15–16 TUIR / D.P.R. 322/1998",
                    amountCents = snap.estimated730OutcomeCents,
                    severity = AdvisorSeverity.POSITIVE,
                ),
            )
        }

        val isTeacher = (person.schoolProfile?.staffCategory ?: person.currentService?.staffCategory) == StaffCategory.TEACHER
        val contract = person.currentService?.contract ?: person.schoolProfile?.contractType
        if (isTeacher && contract in setOf(ContractType.PERMANENT, ContractType.FIXED_TERM_UNTIL_31_AUGUST, ContractType.FIXED_TERM_UNTIL_30_JUNE)) {
            val extraNote = if (contract == ContractType.FIXED_TERM_UNTIL_30_JUNE) {
                "Anche per supplenze fino al 30 giugno la giurisprudenza (Cassazione / Corte di Giustizia UE) riconosce il diritto ai 500 € annui."
            } else {
                "Ti spettano 500 €/anno per libri, corsi, hardware, software e biglietti culturali."
            }
            add(
                AdvisorFinding(
                    id = "credit_carta_docente",
                    title = "Carta del Docente (500 €/anno)",
                    summary = extraNote,
                    actionHint = "Controlla il saldo residuo su cartadeldocente.istruzione.it: gli importi non spesi entro il 31 agosto del secondo anno scadono.",
                    legalReference = "L. 107/2015 art. 1 c.121 · D.L. 69/2023 · Cass. 29961/2023",
                    amountCents = FiscalRules.CartaDocenteAnnualCents,
                    severity = AdvisorSeverity.POSITIVE,
                ),
            )
        }

        if (contract == ContractType.SHORT_SUBSTITUTION) {
            val missingRpdCount = payslips.count { slip ->
                slip.referenceMonth.year >= today.year - 5 &&
                    slip.earnings.isNotEmpty() &&
                    slip.earnings.none { line ->
                        val text = line.description.lowercase()
                        text.containsWord("rpd") || "retribuzione professionale" in text || text.containsWord("cia") || "compenso individuale" in text
                    }
            }
            if (missingRpdCount > 0) {
                val perMonth = if (isTeacher) RpdMonthlyEstimateCents else CiaMonthlyEstimateCents
                val estimated = missingRpdCount * perMonth
                val label = if (isTeacher) "RPD (Retribuzione Professionale Docenti)" else "CIA (Compenso Individuale Accessorio)"
                add(
                    AdvisorFinding(
                        id = "credit_rpd_cia_arrears",
                        title = "Possibili arretrati $label",
                        summary = "Rilevati $missingRpdCount cedolini degli ultimi 5 anni senza voce $label: potresti recuperare circa ${euros(estimated)}.",
                        actionHint = "Verifica i contratti brevi degli ultimi 5 anni (termine di prescrizione) e valuta diffida/ricorso tramite sindacato scuola.",
                        legalReference = "Art. 7 CCNL Scuola · Cass. ord. 20015/2018 e 6293/2020",
                        amountCents = estimated,
                        severity = AdvisorSeverity.POSITIVE,
                    ),
                )
            }
        }

        val noipaCu = certificates.firstOrNull { it.taxYear == year && it.hasReadAmounts }
        if (snap.totalIncomeCents in 850_000L..1_500_000L && (noipaCu?.integrativeTreatmentCents ?: 0L) == 0L) {
            add(
                AdvisorFinding(
                    id = "credit_integrative_treatment",
                    title = "Trattamento Integrativo (ex Bonus Renzi) non erogato",
                    summary = "Con un reddito di ${euros(snap.totalIncomeCents)} (sotto 15.000 €) potresti aver diritto fino a 1.200 € nel 730 se non li hai già ricevuti in busta paga.",
                    actionHint = "Controlla la casella 391 della CU: se è vuota, il credito viene riconosciuto automaticamente nel 730.",
                    legalReference = "D.L. 3/2020 art. 1",
                    amountCents = FiscalRules.IntegrativeTreatmentMaxCents,
                    severity = AdvisorSeverity.POSITIVE,
                ),
            )
        }
        val cuneoCapacity = FiscalRules.grossIrpefCents(snap.totalIncomeCents, year) > FiscalRules.employmentDeductionCents(snap.totalIncomeCents)
        val cuneoBonus = if (cuneoCapacity) FiscalRules.cuneo2025TaxFreeBonusCents(snap.totalIncomeCents, year) else 0L
        if (year >= 2025 && cuneoBonus > 0L) {
            add(
                AdvisorFinding(
                    id = "credit_cuneo_2025",
                    title = "Somma esente Cuneo Fiscale $year",
                    summary = "Per redditi fino a 20.000 €, la Legge di Bilancio riconosce una somma esente stimata in ${euros(cuneoBonus)}/anno.",
                    actionHint = "Verifica nei cedolini NoiPA la voce di indennità taglio cuneo; se non erogata mese per mese, viene recuperata nel 730.",
                    legalReference = "L. 207/2024 art. 1 commi 4–9",
                    amountCents = cuneoBonus,
                    severity = AdvisorSeverity.INFO,
                ),
            )
        }

        if (contract == ContractType.FIXED_TERM_UNTIL_30_JUNE) {
            val takenVacationDays = absences
                .filter { it.category == AbsenceCategory.ANNUAL_LEAVE && it.startDate.year == year }
                .sumOf { it.days }
            if (takenVacationDays < 20) {
                add(
                    AdvisorFinding(
                        id = "credit_unused_vacation",
                        title = "Ferie non godute (contratto al 30 giugno)",
                        summary = "Hai registrato solo $takenVacationDays giorni di ferie nel $year: i giorni residui non fruiti (al netto della sospensione lezioni) vanno monetizzati a fine contratto.",
                        actionHint = "Non presentare domanda di ferie se il dirigente non ti ha invitato formalmente per iscritto a fruirne (Cassazione 2024): conserva l'ultimo cedolino per verificare la liquidazione.",
                        legalReference = "Art. 38 CCNL 2019-21 · Cass. 16715/2024",
                        severity = AdvisorSeverity.POSITIVE,
                    ),
                )
            }
        }

        val minorChildren = person.dependents.count { dep ->
            dep.isChild && dep.birthDate?.let { Period.between(it, today).years < 18 } == true
        }
        val children18To20 = person.dependents.count { dep ->
            dep.isChild && dep.birthDate?.let { Period.between(it, today).years in 18..20 } == true
        }
        val under1Children = person.dependents.count { dep ->
            dep.isChild && dep.birthDate?.let { Period.between(it, today).years < 1 } == true
        }
        val disabledChildren = person.dependents.count { it.isChild && it.hasLaw104 }
        val monthlyAuu = FiscalRules.estimateMonthlyAuuCents(
            iseeCents = plan.fiscalDossier.isee.valueCents,
            minorChildrenCount = minorChildren,
            adultChildren18To20Count = children18To20,
            under1ChildrenCount = under1Children,
            disabledChildrenCount = disabledChildren,
        )
        if (monthlyAuu > 0L) {
            val iseeMissing = plan.fiscalDossier.isee.valueCents == null
            add(
                AdvisorFinding(
                    id = "credit_auu",
                    title = "Assegno Unico Universale (stima ${euros(monthlyAuu)}/mese)",
                    summary = if (iseeMissing) {
                        "Stima calcolata sulla fascia minima perché non hai inserito l'ISEE. Con ISEE aggiornato l'importo può salire fino a 201 €/mese per figlio."
                    } else {
                        "In base ai figli inseriti in Anagrafica e al tuo ISEE, ti spettano circa ${euros(monthlyAuu * 12L)}/anno."
                    },
                    actionHint = "Rinnova la DSU ISEE ogni anno entro il 28 febbraio su inps.it per non scendere automaticamente alla fascia minima da marzo.",
                    legalReference = "D.Lgs. 230/2021 (Assegno Unico Universale)",
                    amountCents = monthlyAuu * 12L,
                    severity = if (iseeMissing) AdvisorSeverity.WARNING else AdvisorSeverity.POSITIVE,
                ),
            )
        }

        if (deductions.dependentDeductionCents > 0L) {
            add(
                AdvisorFinding(
                    id = "credit_dependents",
                    title = "Detrazioni familiari a carico",
                    summary = "Con coniuge o figli ≥ 21 anni a carico hai diritto a circa ${euros(deductions.dependentDeductionCents)}/anno di detrazione IRPEF.",
                    actionHint = "Verifica su NoiPA (Servizi → Gestione familiari a carico) che i codici fiscali siano attivi, oppure recuperali nel 730.",
                    legalReference = "Art. 12 TUIR",
                    amountCents = deductions.dependentDeductionCents,
                    severity = AdvisorSeverity.POSITIVE,
                ),
            )
        }
    }

    private fun buildDebtsAndRisks(
        year: Int,
        snap: YearlyTaxSnapshot,
        deductions: YearDeductionComputation,
        certificates: List<TaxCertificate>,
        plan: FamilyPlan,
        today: LocalDate,
    ): List<AdvisorFinding> = buildList {
        if (snap.multiCuRisk) {
            val estimatedDebt = (-snap.estimated730OutcomeCents).coerceAtLeast(0L)
            add(
                AdvisorFinding(
                    id = "risk_multi_cu",
                    title = "Attenzione: ${snap.cuCount} CU nello stesso anno (rischio conguaglio)",
                    summary = "Hai più fonti di reddito nel $year (es. NoiPA + INPS NASpI o altro datore). Ogni ente tassa solo la propria quota, quindi nel 730 i redditi si sommano e può emergere un debito IRPEF + acconto a novembre.",
                    actionHint = if (estimatedDebt > 0L) {
                        "Accantona circa ${euros(estimatedDebt)} per il saldo 730 (e valuta la rateizzazione in busta paga). Puoi chiedere al datore di applicare un'aliquota IRPEF più alta o rinunciare alla doppia detrazione."
                    } else {
                        "Verifica sempre tutte le CU insieme nel 730: con 2 o più CU la presentazione della dichiarazione è obbligatoria."
                    },
                    legalReference = "Art. 23 D.P.R. 600/1973 · Obbligo 730 con più CU",
                    amountCents = estimatedDebt.takeIf { it > 0L },
                    severity = AdvisorSeverity.CRITICAL,
                ),
            )
        } else if (snap.estimated730OutcomeCents <= -5_000L) {
            val debt = -snap.estimated730OutcomeCents
            add(
                AdvisorFinding(
                    id = "risk_730_debt",
                    title = "Possibile 730 a debito (${euros(debt)})",
                    summary = "Le ritenute IRPEF versate (${euros(snap.totalIrpefWithheldCents)}) risultano inferiori all'imposta netta stimata (${euros(snap.estimatedIrpefDueCents)}).",
                    actionHint = "Inserisci tutte le spese detraibili (farmaci, visite, affitto, mutuo, Fondo Espero) entro il 31 dicembre per ridurre o azzerare il debito.",
                    legalReference = "Art. 11–13 TUIR",
                    amountCents = debt,
                    severity = AdvisorSeverity.CRITICAL,
                ),
            )
        }

        val noipaCu = certificates.firstOrNull { it.taxYear == year && it.hasReadAmounts }
        val extraIntegrative = plan.fiscalDossier.extraCus.filter { it.taxYear == year }.sumOf { it.integrativeTreatmentCents }
        val totalIntegrative = (noipaCu?.integrativeTreatmentCents ?: 0L) + extraIntegrative
        if (totalIntegrative > 0L && snap.totalIncomeCents > 2_800_000L) {
            add(
                AdvisorFinding(
                    id = "risk_integrative_clawback",
                    title = "Restituzione Trattamento Integrativo",
                    summary = "Hai ricevuto ${euros(totalIntegrative)} di Trattamento Integrativo nel $year, ma il reddito complessivo (${euros(snap.totalIncomeCents)}) supera i 28.000 €: l'importo andrà restituito nel 730.",
                    actionHint = "Puoi disattivare l'erogazione automatica su NoiPA (Servizi → Trattamento integrativo) per evitare conguagli l'anno prossimo.",
                    legalReference = "D.L. 3/2020 art. 1",
                    amountCents = totalIntegrative,
                    severity = AdvisorSeverity.CRITICAL,
                ),
            )
        }

        if (deductions.incapienzaLostCents > 0L) {
            add(
                AdvisorFinding(
                    id = "risk_incapienza",
                    title = "Attenzione: incapienza IRPEF (${euros(deductions.incapienzaLostCents)})",
                    summary = "Le tue detrazioni superano l'IRPEF effettivamente trattenuta: la parte eccedente (${euros(deductions.incapienzaLostCents)}) non viene rimborsata dallo Stato.",
                    actionHint = "Se hai un coniuge capiente, valuta di intestare le spese condivise (es. figli, istruzione) a chi ha più IRPEF da recuperare.",
                    legalReference = "Art. 11 c.3 TUIR (capienza imposta lorda)",
                    amountCents = deductions.incapienzaLostCents,
                    severity = AdvisorSeverity.WARNING,
                ),
            )
        }

        if (deductions.untraceableCashCents > 0L) {
            add(
                AdvisorFinding(
                    id = "risk_cash_untraceable",
                    title = "Spese in contanti non detraibili (${euros(deductions.untraceableCashCents)})",
                    summary = "Hai registrato spese potenzialmente detraibili pagate in contanti (#contanti): la legge le esclude dal 730 (eccetto farmaci, dispositivi medici e prestazioni SSN/ospedali).",
                    actionHint = "Paga sempre visite private, sport, istruzione, veterinario e trasporti con carta, bancomat o bonifico e conserva la ricevuta.",
                    legalReference = "L. 160/2019 art. 1 c.679 (obbligo tracciabilità)",
                    amountCents = deductions.untraceableCashCents,
                    severity = AdvisorSeverity.WARNING,
                ),
            )
        }

        if (snap.payslipVsCuMismatch) {
            add(
                AdvisorFinding(
                    id = "risk_cu_mismatch",
                    title = "Differenza tra somma cedolini e CU $year",
                    summary = "Il totale dei cedolini scaricati differisce in modo significativo dal reddito in Certificazione Unica $year (possibili arretrati a tassazione separata o cedolini mancanti).",
                    actionHint = "Controlla in NoiPA → Documenti se mancano cedolini straordinari o arretrati prima di confermare il 730 precompilato.",
                    legalReference = "D.P.R. 322/1998 (Certificazione Unica)",
                    severity = AdvisorSeverity.WARNING,
                ),
            )
        }

        if (year == today.year && today.monthValue in listOf(10, 11, 12, 1, 2)) {
            add(
                AdvisorFinding(
                    id = "risk_noipa_conguaglio",
                    title = "Periodo di conguaglio fiscale NoiPA",
                    summary = "A febbraio NoiPA effettua il conguaglio IRPEF/addizionali dell'anno precedente: se hai avuto compensi accessori (FIS, esami, ore eccedenti) o scatti, il netto di febbraio può subire una trattenuta.",
                    actionHint = "Tieni una piccola riserva nel Bilancio per il cedolino di febbraio e verifica il dettaglio voci appena disponibile.",
                    legalReference = "Art. 23 c.3 D.P.R. 600/1973",
                    severity = AdvisorSeverity.INFO,
                ),
            )
        }
    }

    private fun buildReliefsAndBenefits(
        year: Int,
        snap: YearlyTaxSnapshot,
        deductions: YearDeductionComputation,
        plan: FamilyPlan,
        person: FiscalPersonContext,
        today: LocalDate,
    ): List<AdvisorFinding> = buildList {
        val medicalAdvice = when {
            deductions.medicalSpentCents == 0L -> AdvisorFinding(
                id = "relief_medical_start",
                title = "Medicine e visite: recupera il 19% sul 730",
                summary = "Non hai ancora registrato spese sanitarie nel $year. Inserendo farmaci, ticket e visite nella categoria Salute del Bilancio, Koradest calcola automaticamente il rimborso oltre la franchigia di 129,11 €.",
                actionHint = "Chiedi sempre lo scontrino parlante con il tuo Codice Fiscale. Per farmaci, dispositivi CE e ticket SSN vale anche il contante; per visite private serve pagamento tracciabile (carta/bonifico).",
                legalReference = "Art. 15 c.1 lett. c TUIR · L. 160/2019",
                severity = AdvisorSeverity.INFO,
            )
            deductions.medicalFranchiseRemainingCents > 0L -> AdvisorFinding(
                id = "relief_medical_franchise",
                title = "Spese mediche: mancano ${euros(deductions.medicalFranchiseRemainingCents)} alla franchigia",
                summary = "Hai speso ${euros(deductions.medicalSpentCents)} in salute nel $year. Fino a 129,11 € non c'è rimborso; superata la soglia recuperi il 19% su ogni euro in più.",
                actionHint = "Continua a registrare tutti gli scontrini parlanti di farmacia (anche dei familiari a carico) nella categoria Salute.",
                legalReference = "Art. 15 c.1 lett. c TUIR",
                severity = AdvisorSeverity.INFO,
            )
            else -> {
                val eligible = if (deductions.hasLaw104Exemption) deductions.medicalSpentCents else (deductions.medicalSpentCents - FiscalRules.MedicalFranchiseCents).coerceAtLeast(0L)
                val rec = (eligible * 19L) / 100L
                AdvisorFinding(
                    id = "relief_medical_active",
                    title = "Spese mediche detraibili: recupero stimato ${euros(rec)}",
                    summary = "Hai registrato ${euros(deductions.medicalSpentCents)} in spese sanitarie nel $year: superata la franchigia, recuperi il 19% (${euros(rec)}) sul 730.",
                    actionHint = "Conserva gli scontrini parlanti e le ricevute POS nel Vault Documenti (categoria Spese 730) per 5 anni.",
                    legalReference = "Art. 15 c.1 lett. c TUIR",
                    amountCents = rec,
                    severity = AdvisorSeverity.POSITIVE,
                )
            }
        }
        add(medicalAdvice)

        if (deductions.nidoSpentCents > 0L) {
            add(
                AdvisorFinding(
                    id = "relief_bonus_nido",
                    title = "Asilo Nido: scegli tra Bonus Nido INPS e detrazione 730",
                    summary = "La detrazione 730 (19% su max 632 € = 120 €) NON è cumulabile con il Bonus Nido INPS (fino a 3.000–3.600 €/anno).",
                    actionHint = "Nella quasi totalità dei casi conviene richiedere il Bonus Nido INPS anziché scaricare le rette nel 730.",
                    legalReference = "L. 232/2016 art. 1 c.355 · L. 207/2024",
                    severity = AdvisorSeverity.WARNING,
                ),
            )
        }

        if (deductions.hasLaw104Exemption) {
            add(
                AdvisorFinding(
                    id = "relief_law_104",
                    title = "Agevolazioni fiscali Legge 104/1992",
                    summary = "In Anagrafica risulta Legge 104 attiva: hai diritto a deduzione integrale delle spese mediche generiche/assistenza specifica, detrazione 19% senza franchigia per sussidi tecnici/informatici, IVA al 4% e detrazione/esenzione bollo auto.",
                    actionHint = "Porta il verbale L.104 al CAF o verifica nel 730 precompilato i righi E3 (mezzi/sussidi) ed E25 (spese mediche interamente deducibili).",
                    legalReference = "Art. 10 c.1 lett. b e Art. 15 TUIR · L. 104/1992",
                    severity = AdvisorSeverity.POSITIVE,
                ),
            )
        }

        val isee = plan.fiscalDossier.isee.valueCents
        val iseeExpired = plan.fiscalDossier.isee.expiresOn?.isBefore(today) == true
        if (isee == null || iseeExpired) {
            add(
                AdvisorFinding(
                    id = "relief_isee_missing",
                    title = if (iseeExpired) "ISEE scaduto: aggiornalo subito" else "Inserisci il tuo ISEE per sbloccare le agevolazioni",
                    summary = "Senza ISEE aggiornato perdi la fascia piena dell'Assegno Unico, il Bonus Nido maggiorato, il Bonus Sociale bollette e il Bonus Psicologo.",
                    actionHint = "Richiedi la DSU precompilata gratis sul sito INPS con SPID/CIE e inserisci qui il valore ISEE.",
                    legalReference = "D.P.C.M. 159/2013 (Disciplina ISEE)",
                    severity = AdvisorSeverity.WARNING,
                ),
            )
        } else {
            val eligiblePerks = buildList {
                if (isee <= 953_000L) add("Bonus Sociale Luce/Gas/Acqua automatico in bolletta")
                if (isee <= 1_500_000L) add("Carta Dedicata a Te (se nucleo ≥ 3 componenti)")
                if (isee <= 1_722_733L) add("Assegno Unico fascia massima (~201 €/mese a figlio)")
                if (isee <= 2_500_000L) add("Bonus Nido INPS massimo (fino a 3.000–3.600 €/anno)")
                if (isee <= 5_000_000L) add("Bonus Psicologo (fino a 1.500 € su bando INPS)")
            }
            if (eligiblePerks.isNotEmpty()) {
                add(
                    AdvisorFinding(
                        id = "relief_isee_active",
                        title = "Agevolazioni accessibili col tuo ISEE (${euros(isee)})",
                        summary = eligiblePerks.joinToString(" · "),
                        actionHint = "Verifica i bandi aperti sul portale INPS: il Bonus Sociale luce/gas viene applicato automaticamente con la DSU.",
                        legalReference = "D.P.C.M. 159/2013 · Leggi di Bilancio 2024–2026",
                        severity = AdvisorSeverity.POSITIVE,
                    ),
                )
            }
        }

        val esperoHeadroom = (FiscalRules.pensionFundDeductionCapCents(year) - deductions.esperoAnnualCents).coerceAtLeast(0L)
        if (deductions.esperoAnnualCents > 0L && esperoHeadroom > 50_000L && snap.totalIncomeCents > 1_500_000L) {
            val marginal = FiscalRules.marginalRatePercent(snap.totalIncomeCents, year)
            add(
                AdvisorFinding(
                    id = "relief_espero_headroom",
                    title = "Spazio fiscale Fondo Espero ancora disponibile",
                    summary = "Hai versato ${euros(deductions.esperoAnnualCents)} su ${euros(FiscalRules.pensionFundDeductionCapCents(year))} deducibili: hai ancora ${euros(esperoHeadroom)} di capienza. Ogni 1.000 € versati entro il 31 dicembre ti fanno risparmiare ${marginal * 10} € di IRPEF.",
                    actionHint = "Apri la scheda Fondo Espero qui nel Consulente per simulare l'impatto sul tuo TFR e sulla pensione.",
                    legalReference = "Art. 8 c.4 D.Lgs. 252/2005",
                    severity = AdvisorSeverity.INFO,
                ),
            )
        }
    }

    private fun buildGuides(): List<AdvisorGuide> = listOf(
        AdvisorGuide(
            id = "guide_espero",
            title = "Cos'è il Fondo Espero? Guida semplice (Pro e Contro)",
            subtitle = "Il fondo pensione complementare del personale scuola, spiegato da zero",
            legalReference = "D.Lgs. 252/2005 · Accordo ARAN 16/11/2023",
            bullets = listOf(
                "A cosa serve: trasforma il tuo TFR futuro in una pensione integrativa gestita da un fondo negoziale senza scopo di lucro (costi molto più bassi di banche e assicurazioni).",
                "Il grande vantaggio: se versi almeno l'1% dello stipendio, lo Stato aggiunge un altro 1% GRATIS ogni mese, più il 6,91% del TFR.",
                "Tasse ridotte: i contributi si deducono dal reddito fino al limite annuo di legge (risparmi il 23%–43% subito) e alla pensione paghi tra il 15% e il 9% di tasse (contro almeno il 23% del TFR INPS).",
                "Silenzio-assenso (Accordo ARAN 16/11/2023): chi è stato assunto a tempo indeterminato dopo il 1° gennaio 2019 riceve l'informativa dalla scuola e ha 9 mesi per decidere; se non dice nulla viene iscritto automaticamente al comparto Garanzia.",
                "Contro da sapere: la scelta è irreversibile (il TFR non torna in INPS), il capitale oscilla coi mercati e alla pensione il ritiro 100% in contanti dipende dall'importo accumulato.",
            ),
        ),
        AdvisorGuide(
            id = "guide_medical_730",
            title = "Medicine, visite e 730: come recuperare il 19%",
            subtitle = "Regole pratiche su scontrino parlante, franchigia e contanti",
            legalReference = "Art. 15 c.1 lett. c TUIR · L. 160/2019",
            bullets = listOf(
                "Franchigia 129,11 €: sommi tutte le spese sanitarie dell'anno (tue e dei familiari a carico). Sulla parte oltre 129,11 € lo Stato ti restituisce il 19% nel 730.",
                "Scontrino parlante: in farmacia mostra sempre la Tessera Sanitaria. Lo scontrino deve riportare il Codice Fiscale e la dicitura 'Farmaco', 'Medicinale' o 'Dispositivo Medico CE' (gli integratori/parafarmaci non si scaricano).",
                "Contanti vs Carta: puoi pagare in contanti SOLO farmaci, dispositivi medici CE e ticket/visite in ospedali pubblici o strutture convenzionate SSN. Tutte le visite private, dentista e analisi private richiedono pagamento tracciabile (carta, bancomat, bonifico).",
                "Come fare in Koradest: inserisci le spese nella categoria 'Salute' del Bilancio (senza tag #contanti se pagate con carta) e allega la foto nel Vault Documenti.",
            ),
        ),
        AdvisorGuide(
            id = "guide_multi_cu",
            title = "Perché con 2 CU (es. NoiPA + NASpI) si può andare a debito?",
            subtitle = "La trappola più comune per i precari della scuola",
            legalReference = "Art. 23 D.P.R. 600/1973 · Art. 13 TUIR",
            bullets = listOf(
                "Se nello stesso anno lavori a scuola (CU NoiPA) e prendi la NASpI estiva (CU INPS), ciascun ente calcola le tasse come se fosse il tuo unico reddito, applicando solo lo scaglione basso del 23% e doppie detrazioni.",
                "Nel 730 dell'anno successivo i due redditi si sommano: spesso si supera lo scaglione o si riducono le detrazioni da lavoro dipendente, generando un debito tra 600 € e 2.500 € (più l'acconto di novembre).",
                "Cosa fare subito: inserisci qui in Koradest la tua CU INPS (o altre CU) nella tab 'Storico & 730' per vedere in anticipo la stima reale e accantonare la somma senza sorprese.",
            ),
        ),
        AdvisorGuide(
            id = "guide_aran_rights",
            title = "Diritti CCNL Scuola & ARAN: cosa controllare ogni anno",
            subtitle = "RPD/CIA, Carta Docente, ferie 30 giugno e scatti",
            legalReference = "CCNL Istruzione e Ricerca 2019-21 & 2022-24",
            bullets = listOf(
                "Supplenze brevi: controlla che nei cedolini compaia RPD (docenti) o CIA (ATA). In assenza, puoi recuperare gli arretrati degli ultimi 5 anni.",
                "Carta del Docente (500 €): spetta ai docenti di ruolo e ai supplenti al 31/08 (e al 30/06 secondo Cassazione). Spendi il residuo prima della scadenza biennale del 31 agosto.",
                "Ferie al 30 giugno: i giorni di ferie non goduti vanno pagati a fine contratto se il dirigente non ti ha formalmente avvisato per iscritto che li avresti persi.",
                "Scatti di anzianità (0–9–15–21–28–35 anni): dopo la conferma in ruolo chiedi la ricostruzione di carriera per far valere gli anni di preruolo e passare di fascia stipendiale.",
            ),
        ),
    )

    private fun withoutEmployeeContributions(grossCents: Long): Long =
        grossCents * (10_000L - GrossNetCalculator.DefaultSocialBasisPoints) / 10_000L

    private fun euros(cents: Long): String {
        val negative = cents < 0L
        val absCents = abs(cents)
        val whole = absCents / 100L
        val decimals = absCents % 100L
        val grouped = whole.toString().reversed().chunked(3).joinToString(".").reversed()
        val sign = if (negative) "−" else ""
        return "$sign$grouped,${decimals.toString().padStart(2, '0')} €"
    }
}
