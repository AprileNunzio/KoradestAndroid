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

internal fun FiscalAdvisorEngine.computeYearDeductions(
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
