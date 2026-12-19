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

internal fun FiscalAdvisorEngine.buildDebtsAndRisks(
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

internal fun FiscalAdvisorEngine.buildReliefsAndBenefits(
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

internal fun FiscalAdvisorEngine.buildGuides(): List<AdvisorGuide> = listOf(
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
