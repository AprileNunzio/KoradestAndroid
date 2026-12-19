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

internal fun FiscalAdvisorEngine.buildYearSnapshot(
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

internal fun FiscalAdvisorEngine.buildCreditsOwed(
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
