package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.Loan
import com.nunziotech.koradest.core.model.LoanKind
import com.nunziotech.koradest.core.model.SideIncomeProfile
import com.nunziotech.koradest.core.model.SideJobKind
import com.nunziotech.koradest.core.model.StaffCategory
import kotlin.math.roundToLong

data class LostMoneyOpportunity(
    val id: String,
    val title: String,
    val estimatedAmountCents: Long,
    val periodLabel: String,
    val summary: String,
    val actionHint: String,
    val legalReference: String,
)

data class ExtraTaskNetComparison(
    val id: String,
    val title: String,
    val grossLabel: String,
    val grossTotalCents: Long,
    val netTotalCents: Long,
    val netHourlyCents: Long?,
    val effectiveTaxPercent: Double,
    val crossesBracket: Boolean,
)

data class SideJobSimulation(
    val kind: SideJobKind,
    val grossAnnualCents: Long,
    val taxAndContribCents: Long,
    val netAnnualCents: Long,
    val netMonthlyCents: Long,
    val monthlyTaxSetAsideCents: Long,
    val flatTaxSavingVsOrdinaryCents: Long,
    val forfettarioCapExceeded: Boolean,
    val forfettarioCapCents: Long,
    val authorizationNote: String,
    val summary: String,
)

data class CompatibilityRule(
    val title: String,
    val requirement: String,
    val detail: String,
)

data class IncomeBoostReport(
    val opportunities: List<LostMoneyOpportunity>,
    val totalPotentialAnnualGainCents: Long,
    val extraTaskRankings: List<ExtraTaskNetComparison>,
    val sideJobSimulation: SideJobSimulation,
    val multiCuRecommendedMonthlySetAsideCents: Long,
    val compatibilityRules: List<CompatibilityRule>,
)

object IncomeBoostEngine {

    private const val ForfettarioEmployeeCapCents = 3_500_000L // 35.000 € (Legge di Bilancio 2025/2026)
    private const val InpsLoanRefinanceRateBps = 380 // ~3,80% TAN medio prestito pluriennale/piccolo prestito INPS ex-INPDAP
    private const val PrivateLessonsFlatRate = 0.15
    private const val OccasionalThresholdCents = 500_000L // 5.000 €

    fun analyze(
        baseAnnualTaxableCents: Long,
        staffCategory: StaffCategory?,
        contractType: ContractType?,
        preRoleYearsCount: Int,
        loans: List<Loan>,
        tfrReport: TfrDashboardReport?,
        sideIncome: SideIncomeProfile,
        multiCuEstimatedDebtCents: Long,
        taxYear: Int,
        surtaxRate: Double = FiscalWhatIfSimulator.DefaultSurtaxRate,
    ): IncomeBoostReport {
        val baseIncome = baseAnnualTaxableCents.coerceAtLeast(1_800_000L)
        val opportunities = mutableListOf<LostMoneyOpportunity>()

        // 1. Pre-role career reconstruction opportunity
        if (preRoleYearsCount >= 4) {
            val extraYears = preRoleYearsCount - 4
            val integralGainAnnual = (extraYears * 38_000L).coerceAtMost(240_000L)
            if (integralGainAnnual > 0L) {
                opportunities += LostMoneyOpportunity(
                    id = "career_reconstruction",
                    title = "Ricostruzione carriera pre-ruolo ($preRoleYearsCount anni)",
                    estimatedAmountCents = integralGainAnnual,
                    periodLabel = "stima/anno",
                    summary = "Con $preRoleYearsCount anni di pre-ruolo verifica se la ricostruzione applica la regola «4 anni + 2/3» invece del riconoscimento integrale: la differenza incide su fascia stipendiale e arretrati.",
                    actionHint = "Verifica il decreto di ricostruzione e controlla la prescrizione quinquennale (5 anni) per eventuali arretrati.",
                    legalReference = "Art. 485 D.Lgs. 297/1994 · Cassazione / Corte UE",
                )
            }
        }

        // 2. Carta del Docente for fixed-term teachers
        val isFixedTerm = contractType != null && contractType != ContractType.PERMANENT
        if (staffCategory == StaffCategory.TEACHER && isFixedTerm) {
            opportunities += LostMoneyOpportunity(
                id = "carta_docente_precari",
                title = "Carta del Docente per precari",
                estimatedAmountCents = 50_000L,
                periodLabel = "per anno scolastico",
                summary = "I docenti con contratto annuale al 31 agosto (e, secondo giurisprudenza consolidata, anche al 30 giugno / supplenze equivalenti) hanno diritto al bonus formazione da 500 €.",
                actionHint = "Verifica l'accredito su cartadeldocente.istruzione.it o conserva i contratti per eventuale diffida entro 5 anni.",
                legalReference = "L. 107/2015 · D.L. 69/2023 · Consiglio di Stato",
            )
        }

        // 3. Refinancing expensive loans with INPS ex-INPDAP
        val highRateLoans = loans.filter {
            it.residualCents > 100_000L &&
                it.kind != LoanKind.MORTGAGE &&
                it.rateBps > InpsLoanRefinanceRateBps + 120
        }
        if (highRateLoans.isNotEmpty()) {
            val annualInterestSaving = highRateLoans.sumOf { loan ->
                val spread = (loan.rateBps - InpsLoanRefinanceRateBps).coerceAtLeast(0) / 10_000.0
                (loan.residualCents * spread).roundToLong()
            }
            if (annualInterestSaving >= 12_000L) {
                opportunities += LostMoneyOpportunity(
                    id = "inps_loan_refinance",
                    title = "Rifinanziamento prestiti con INPS ex-INPDAP",
                    estimatedAmountCents = annualInterestSaving,
                    periodLabel = "risparmio interessi/anno",
                    summary = "Hai ${highRateLoans.size} prestiti/cessioni con TAN superiore al 5%: il Piccolo Prestito o Prestito Pluriennale INPS (Gestione Unitaria) offre tassi intorno al 3,5%–4,25%.",
                    actionHint = "Simula l'estinzione anticipata e richiedi il preventivo sul portale INPS (Credito e Welfare).",
                    legalReference = "Regolamento Prestiti INPS Gestione Dipendenti Pubblici",
                )
            }
        }

        // 4. Overdue TD TFR
        if (tfrReport != null && tfrReport.overdueCount > 0 && tfrReport.totalPendingTdNetCents > 0L) {
            opportunities += LostMoneyOpportunity(
                id = "overdue_tfr_td",
                title = "TFR supplenze oltre 15 mesi (${tfrReport.overdueCount} contratti)",
                estimatedAmountCents = tfrReport.totalPendingTdNetCents,
                periodLabel = "netto stimato in attesa",
                summary = "Risultano contratti a tempo determinato conclusi da oltre 15 mesi con TFR ancora segnato «In attesa INPS».",
                actionHint = "Controlla lo stato pratica su MyINPS → Prestazioni e Servizi → TFR e invia un sollecito via INPS Risponde.",
                legalReference = "Art. 3 D.L. 79/1997 · Termini liquidazione TFR INPS",
            )
        }

        // Extra tasks net/hour rankings
        val taskTemplates = if (staffCategory == StaffCategory.ATA) {
            listOf(
                Triple("ata_overtime", "Straordinario ATA (20 ore)", 29_000L to 20),
                Triple("ata_fis", "Incarico FIS / Specifico ATA", 60_000L to null),
                Triple("ata_pnrr", "Supporto PNRR (30 ore)", 57_000L to 30),
                Triple("ata_pos_econ", "Posizione Economica ATA (annua)", 70_000L to null),
            )
        } else {
            listOf(
                Triple("doc_pnrr_esperto", "Esperto PNRR (20 ore · 79 €/h lordo)", 158_000L to 20),
                Triple("doc_recupero", "Corsi di recupero (15 ore · 50 €/h)", 75_000L to 15),
                Triple("doc_pnrr_tutor", "Tutor PNRR (20 ore · 34 €/h lordo)", 68_000L to 20),
                Triple("doc_ore_ecc", "Ore eccedenti (20 ore · ~25 €/h)", 50_000L to 20),
                Triple("doc_fis", "Funzione Strumentale / FIS", 120_000L to null),
                Triple("doc_esami", "Commissario Esame di Stato", 100_000L to null),
            )
        }

        val extraRankings = taskTemplates.map { (id, title, grossAndHours) ->
            val (gross, hours) = grossAndHours
            val sim = FiscalWhatIfSimulator.simulateExtraTask(
                grossExtraCents = gross,
                currentAnnualTaxableIncomeCents = baseIncome,
                taxYear = taxYear,
                surtaxRate = surtaxRate,
            )
            ExtraTaskNetComparison(
                id = id,
                title = title,
                grossLabel = if (hours != null) "${gross / 100} € ($hours h)" else "${gross / 100} € forfettari",
                grossTotalCents = gross,
                netTotalCents = sim.netInPocketCents,
                netHourlyCents = hours?.let { sim.netInPocketCents / it },
                effectiveTaxPercent = sim.effectiveTaxPercent,
                crossesBracket = sim.crossesBracketWarning,
            )
        }.sortedByDescending { it.netHourlyCents ?: (it.netTotalCents / 30L) }

        val sideSim = simulateSideJob(
            profile = sideIncome,
            baseAnnualTaxableCents = baseIncome,
            taxYear = taxYear,
            surtaxRate = surtaxRate,
        )

        val multiCuMonthly = when {
            multiCuEstimatedDebtCents > 0L -> (multiCuEstimatedDebtCents / 12L).coerceAtLeast(1_000L)
            sideSim.monthlyTaxSetAsideCents > 0L -> sideSim.monthlyTaxSetAsideCents
            else -> 0L
        }

        val rules = listOf(
            CompatibilityRule(
                title = "Lezioni private / Ripetizioni",
                requirement = "Autorizzazione del Dirigente Scolastico",
                detail = "Consentite a studenti non della propria scuola/classi. Puoi optare per l'imposta sostitutiva al 15% (L. 145/2018) invece dell'IRPEF ordinaria!",
            ),
            CompatibilityRule(
                title = "Libera professione (Avvocati, Ingegneri, Architetti, ecc.)",
                requirement = "Autorizzazione DS (art. 508 D.Lgs. 297/1994)",
                detail = "Consentita ai docenti se non pregiudica l'orario di servizio. Per accedere al Regime Forfettario verifica che il reddito da lavoro dipendente dell'anno precedente non superi 35.000 €.",
            ),
            CompatibilityRule(
                title = "Collaborazioni occasionali e formazione",
                requirement = "Autorizzazione PA (escluse attività libere art. 53 c.6)",
                detail = "Convegni, seminari, pubblicazioni e diritti d'autore sono generalmente liberi. Sotto 5.000 €/anno le prestazioni occasionali non pagano Gestione Separata INPS.",
            ),
            CompatibilityRule(
                title = "Attività commerciale / Impresa / Secondo impiego privato",
                requirement = "Solo con Part-Time ≤ 50%",
                detail = "Con contratto full-time è vietato svolgere attività commerciali, industriali o un secondo lavoro dipendente privato; diventa possibile chiedendo il part-time non superiore al 50%.",
            ),
        )

        val totalPotential = opportunities.sumOf { it.estimatedAmountCents } +
            sideSim.flatTaxSavingVsOrdinaryCents.coerceAtLeast(0L)

        return IncomeBoostReport(
            opportunities = opportunities,
            totalPotentialAnnualGainCents = totalPotential,
            extraTaskRankings = extraRankings,
            sideJobSimulation = sideSim,
            multiCuRecommendedMonthlySetAsideCents = multiCuMonthly,
            compatibilityRules = rules,
        )
    }

    fun simulateSideJob(
        profile: SideIncomeProfile,
        baseAnnualTaxableCents: Long,
        taxYear: Int,
        surtaxRate: Double = FiscalWhatIfSimulator.DefaultSurtaxRate,
    ): SideJobSimulation {
        val gross = profile.expectedAnnualGrossCents.coerceAtLeast(0L)
        val base = baseAnnualTaxableCents.coerceAtLeast(0L)
        val capExceeded = base > ForfettarioEmployeeCapCents

        if (profile.kind == SideJobKind.NONE || gross == 0L) {
            return SideJobSimulation(
                kind = profile.kind,
                grossAnnualCents = gross,
                taxAndContribCents = 0L,
                netAnnualCents = 0L,
                netMonthlyCents = 0L,
                monthlyTaxSetAsideCents = 0L,
                flatTaxSavingVsOrdinaryCents = 0L,
                forfettarioCapExceeded = capExceeded,
                forfettarioCapCents = ForfettarioEmployeeCapCents,
                authorizationNote = "Seleziona un'attività extra per simulare tasse, netto reale e accantonamento mensile.",
                summary = "Nessun reddito extra configurato.",
            )
        }

        val ordinaryIrpefDelta = (
            FiscalRules.netIrpefCents(base + gross, taxYear) -
                FiscalRules.netIrpefCents(base, taxYear)
            ).coerceAtLeast(0L)
        val ordinarySurtax = (gross * surtaxRate).roundToLong()
        val ordinaryTaxTotal = ordinaryIrpefDelta + ordinarySurtax

        return when (profile.kind) {
            SideJobKind.PRIVATE_LESSONS_15 -> {
                val flatTax = (gross * PrivateLessonsFlatRate).roundToLong()
                val net = (gross - flatTax).coerceAtLeast(0L)
                val saving = (ordinaryTaxTotal - flatTax).coerceAtLeast(0L)
                SideJobSimulation(
                    kind = profile.kind,
                    grossAnnualCents = gross,
                    taxAndContribCents = flatTax,
                    netAnnualCents = net,
                    netMonthlyCents = net / 12L,
                    monthlyTaxSetAsideCents = flatTax / 12L,
                    flatTaxSavingVsOrdinaryCents = saving,
                    forfettarioCapExceeded = false,
                    forfettarioCapCents = ForfettarioEmployeeCapCents,
                    authorizationNote = "Richiede comunicazione/autorizzazione del Dirigente Scolastico; vietato fare ripetizioni ai propri alunni.",
                    summary = "Con la tassa piatta 15% (L. 145/2018) risparmi ~${saving / 100} €/anno rispetto all'IRPEF ordinaria. Metti da parte ${flatTax / 1200} €/mese per il saldo F24.",
                )
            }

            SideJobKind.FORFETTARIO_PIVA -> {
                val coeff = profile.profitabilityCoeffPct.coerceIn(40, 86) / 100.0
                val taxableProfit = (gross * coeff).roundToLong()
                val fundRate = profile.professionalFundRateBps.coerceIn(0, 3000) / 10_000.0
                val fundContrib = (taxableProfit * fundRate).roundToLong()
                val taxBase = (taxableProfit - fundContrib).coerceAtLeast(0L)
                val taxRate = if (profile.startupFivePercent) 0.05 else 0.15
                val flatTax = (taxBase * taxRate).roundToLong()
                val totalBurden = fundContrib + flatTax
                val net = (gross - totalBurden).coerceAtLeast(0L)
                val saving = (ordinaryTaxTotal + fundContrib - totalBurden).coerceAtLeast(0L)
                val summaryText = if (capExceeded) {
                    "Attenzione: il tuo reddito dipendente supera 35.000 €, quindi potresti decadere dal Forfettario (passando al regime ordinario). Verifica con un commercialista."
                } else {
                    "Coefficiente ${profile.profitabilityCoeffPct}%, imposta ${(taxRate * 100).toInt()}% + cassa/contributi. Accantona ${totalBurden / 1200} €/mese per F24 e acconti."
                }
                SideJobSimulation(
                    kind = profile.kind,
                    grossAnnualCents = gross,
                    taxAndContribCents = totalBurden,
                    netAnnualCents = net,
                    netMonthlyCents = net / 12L,
                    monthlyTaxSetAsideCents = totalBurden / 12L,
                    flatTaxSavingVsOrdinaryCents = if (capExceeded) 0L else saving,
                    forfettarioCapExceeded = capExceeded,
                    forfettarioCapCents = ForfettarioEmployeeCapCents,
                    authorizationNote = "Docenti: autorizzazione DS (art. 508 D.Lgs. 297/1994). ATA: solo con part-time ≤ 50%.",
                    summary = summaryText,
                )
            }

            SideJobKind.OCCASIONAL_UNDER_5K -> {
                val excessOver5k = (gross - OccasionalThresholdCents).coerceAtLeast(0L)
                val inpsQuota = (excessOver5k * 0.08).roundToLong() // 1/3 di ~24% Gestione Separata (già assicurato)
                val totalBurden = ordinaryTaxTotal + inpsQuota
                val withholding20 = (gross * 0.20).roundToLong()
                val extraConguaglio = (totalBurden - withholding20).coerceAtLeast(0L)
                val net = (gross - totalBurden).coerceAtLeast(0L)
                SideJobSimulation(
                    kind = profile.kind,
                    grossAnnualCents = gross,
                    taxAndContribCents = totalBurden,
                    netAnnualCents = net,
                    netMonthlyCents = net / 12L,
                    monthlyTaxSetAsideCents = extraConguaglio / 12L,
                    flatTaxSavingVsOrdinaryCents = 0L,
                    forfettarioCapExceeded = false,
                    forfettarioCapCents = ForfettarioEmployeeCapCents,
                    authorizationNote = "Richiede autorizzazione preventiva della PA (art. 53 D.Lgs. 165/2001). Ritenuta 20% in acconto.",
                    summary = if (excessOver5k > 0L) {
                        "Oltre 5.000 € scatta la Gestione Separata INPS sulla parte eccedente. Accantona ${extraConguaglio / 1200} €/mese per il conguaglio 730."
                    } else {
                        "Sotto 5.000 € niente INPS; la ritenuta 20% copre parte dell'IRPEF. Accantona ${extraConguaglio / 1200} €/mese per la differenza sul 730."
                    },
                )
            }

            SideJobKind.SECOND_EMPLOYMENT_CU -> {
                val sim = FiscalWhatIfSimulator.simulateExtraTask(
                    grossExtraCents = gross,
                    currentAnnualTaxableIncomeCents = base,
                    taxYear = taxYear,
                    surtaxRate = surtaxRate,
                )
                // Second employer typically withholds at first bracket (~23%) without knowing NoiPA income
                val typicalSecondCuWithheld = (gross * 0.23).roundToLong()
                val estimatedConguaglioDebt = (sim.irpefDeltaCents + sim.surtaxEstimateCents - typicalSecondCuWithheld)
                    .coerceAtLeast(0L)
                SideJobSimulation(
                    kind = profile.kind,
                    grossAnnualCents = gross,
                    taxAndContribCents = sim.inpsCents + sim.irpefDeltaCents + sim.surtaxEstimateCents,
                    netAnnualCents = sim.netInPocketCents,
                    netMonthlyCents = sim.netInPocketCents / 12L,
                    monthlyTaxSetAsideCents = estimatedConguaglioDebt / 12L,
                    flatTaxSavingVsOrdinaryCents = 0L,
                    forfettarioCapExceeded = false,
                    forfettarioCapCents = ForfettarioEmployeeCapCents,
                    authorizationNote = "Due CU nello stesso anno obbligano alla dichiarazione (730/Redditi) e spesso generano conguaglio a debito.",
                    summary = "Rischio conguaglio 730 stimato: ~${estimatedConguaglioDebt / 100} €. Accantonando ${estimatedConguaglioDebt / 1200} €/mese arrivi pronto a luglio senza shock.",
                )
            }

            SideJobKind.NONE -> error("Handled above")
        }
    }
}
