package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.EsperoProfile
import kotlin.math.pow
import kotlin.math.roundToLong

enum class EsperoVerdict {
    HIGHLY_RECOMMENDED,
    RECOMMENDED_PRUDENT,
    EVALUATE_CAREFULLY,
}

data class EsperoComparisonRow(
    val topic: String,
    val esperoValue: String,
    val tfrInpsValue: String,
)

data class EsperoFaq(
    val question: String,
    val answer: String,
)

data class EsperoSimulationResult(
    val enrolled: Boolean,
    val detectedFromPayslips: Boolean,
    val annualGrossCents: Long,
    val employeePercentBps: Int,
    val compartment: EsperoCompartment,
    val yearsToRetirement: Int,
    val annualEmployeeContributionCents: Long,
    val annualEmployerFreeMatchCents: Long,
    val monthlyEmployeeContributionCents: Long,
    val monthlyEmployerFreeMatchCents: Long,
    val monthlyTaxSavingCents: Long,
    val annualTfrQuotaCents: Long,
    val annualTaxSavingCents: Long,
    val remainingDeductibleHeadroomCents: Long,
    val projectedEsperoNetCents: Long,
    val projectedTfrNetCents: Long,
    val netAdvantageCents: Long,
    val esperoExitTaxPercent: Double,
    val tfrExitTaxPercent: Int,
    val silentConsentAlert: Boolean,
    val verdict: EsperoVerdict,
    val verdictTitle: String,
    val verdictReason: String,
    val comparisonRows: List<EsperoComparisonRow>,
    val faqs: List<EsperoFaq>,
    val pros: List<String>,
    val cons: List<String>,
)

object FondoEsperoSimulator {
    private const val TfsRegimeNote = "Assunto prima del 2001: l'adesione converte il tuo TFS in TFR e la quota accantonata è diversa dal 6,91% usato nel confronto. Il risultato è indicativo: verifica la tua situazione con Espero o con la segreteria."


    private const val EmployerMatchBps = 100
    private const val TfrRate = 0.0691
    private const val TfrAnnualRevaluation = 0.026
    private const val FundReturnTaxRate = 0.20
    private const val TfrRevaluationTaxRate = 0.17

    fun simulate(
        annualGrossCents: Long,
        payslipEsperoAnnualCents: Long,
        profile: EsperoProfile,
        taxYear: Int,
        isFixedTerm: Boolean = false,
    ): EsperoSimulationResult {
        val detected = payslipEsperoAnnualCents > 0L
        val enrolled = profile.enrolled ?: detected
        val gross = annualGrossCents.coerceAtLeast(0L)
        val effectiveGross = if (gross > 0L) gross else 2_400_000L
        val employeeBps = profile.employeePercentBps.coerceIn(100, 1000)
        val years = profile.yearsToRetirement.coerceIn(1, 40)

        val employeeAnnual = if (detected && profile.enrolled == null) {
            payslipEsperoAnnualCents
        } else {
            (effectiveGross * employeeBps) / 10_000L
        }
        val employerMatch = (effectiveGross * EmployerMatchBps) / 10_000L
        val tfrQuota = (effectiveGross * TfrRate).roundToLong()

        val deductionCap = FiscalRules.pensionFundDeductionCapCents(taxYear)
        val deductibleNow = (employeeAnnual + employerMatch).coerceAtMost(deductionCap)
        val deductibleEmployee = employeeAnnual.coerceAtMost((deductionCap - employerMatch).coerceAtLeast(0L))
        val marginalRate = FiscalRules.marginalRatePercent(effectiveGross, taxYear)
        val annualTaxSaving = (FiscalRules.netIrpefCents(effectiveGross, taxYear) -
            FiscalRules.netIrpefCents((effectiveGross - deductibleEmployee).coerceAtLeast(0L), taxYear)).coerceAtLeast(0L)
        val remainingHeadroom = (deductionCap - deductibleNow).coerceAtLeast(0L)

        val monthlyEmployee = employeeAnnual / 12L
        val monthlyEmployer = employerMatch / 12L
        val monthlyTaxSaving = annualTaxSaving / 12L

        val esperoReturn = when (profile.compartment) {
            EsperoCompartment.GARANZIA -> 0.023
            EsperoCompartment.CRESCITA -> 0.042
            EsperoCompartment.DINAMICO -> 0.052
        }

        val totalEsperoAnnual = employeeAnnual + employerMatch + tfrQuota
        val esperoGrossFuture = futureValueAnnuity(totalEsperoAnnual.toDouble(), esperoReturn * (1.0 - FundReturnTaxRate), years)
        val tfrGrossFuture = futureValueAnnuity(tfrQuota.toDouble(), TfrAnnualRevaluation * (1.0 - TfrRevaluationTaxRate), years)

        val participationYears = years + profile.yearsAlreadyParticipated.coerceAtLeast(0)
        val esperoTaxRate = (15.0 - ((participationYears - 15).coerceAtLeast(0) * 0.3)).coerceAtLeast(9.0)
        val tfrTaxRate = maxOf(23, marginalRate)

        val esperoNet = (esperoGrossFuture * (1.0 - esperoTaxRate / 100.0)).roundToLong() +
            (annualTaxSaving * years)
        val tfrNet = (tfrGrossFuture * (1.0 - tfrTaxRate / 100.0)).roundToLong()

        val (verdict, verdictTitle, verdictReason) = when {
            years >= 12 && !isFixedTerm -> Triple(
                EsperoVerdict.HIGHLY_RECOMMENDED,
                "Sì, nel tuo caso conviene molto",
                "Con $years anni davanti alla pensione sfrutti al massimo il +1% dell'Amministrazione (se versi almeno l'1%) (${formatEuro(employerMatch)}/anno), lo sconto IRPEF annuo (${formatEuro(annualTaxSaving)}/anno) e la tassa finale ridotta (${formatPercent(esperoTaxRate)} contro ≥$tfrTaxRate% dell'INPS). Comparto consigliato: Crescita o Dinamico.",
            )
            years >= 12 && isFixedTerm -> Triple(
                EsperoVerdict.HIGHLY_RECOMMENDED,
                "Conviene anche da precario (con un'accortezza)",
                "Anche col contratto a tempo determinato incassi il +1% a carico dell'Amministrazione (se versi almeno l'1%) e paghi meno tasse. Ricorda solo che, se a fine supplenza vuoi i soldi subito in liquidità, dovrai inviare il modulo di riscatto a Espero invece di attendere il TFR INPS automatico.",
            )
            years in 6..11 -> Triple(
                EsperoVerdict.RECOMMENDED_PRUDENT,
                "Conviene, scegliendo il comparto Garanzia",
                "Ti mancano $years anni alla pensione: il contributo dell'Amministrazione (+1%, se versi almeno l'1%) e lo sconto IRPEF restano un vantaggio sicuro. Per proteggere il capitale vicino alla pensione è consigliabile il comparto Garanzia.",
            )
            else -> Triple(
                EsperoVerdict.EVALUATE_CAREFULLY,
                "Valuta con attenzione (pochi anni alla pensione)",
                "Mancando meno di 6 anni alla pensione, il vantaggio fiscale e il +1% dell'Amministrazione sono più contenuti. Se decidi di aderire, usa il comparto Garanzia per evitare oscillazioni di mercato a ridosso dell'uscita.",
            )
        }

        val comparisonRows = listOf(
            EsperoComparisonRow(
                topic = "Contributo extra dell'Amministrazione",
                esperoValue = "+1% dell'Amministrazione (${formatEuro(employerMatch)}/anno)",
                tfrInpsValue = "0 € (nessun contributo)",
            ),
            EsperoComparisonRow(
                topic = "Tasse finali alla pensione",
                esperoValue = "Dal 15% al 9% (tua stima: ${formatPercent(esperoTaxRate)})",
                tfrInpsValue = "Almeno 23% (tua stima: ≥$tfrTaxRate%)",
            ),
            EsperoComparisonRow(
                topic = "Sconto IRPEF ogni anno",
                esperoValue = "Sì, fino a ${formatEuro(deductionCap)}/anno (~${formatEuro(annualTaxSaving)}/anno)",
                tfrInpsValue = "Nessuna deduzione fiscale",
            ),
            EsperoComparisonRow(
                topic = "Anticipi durante il lavoro",
                esperoValue = "75% salute/prima casa, 30% liberi (dopo 8 anni)",
                tfrInpsValue = "Molto limitati nel pubblico impiego",
            ),
            EsperoComparisonRow(
                topic = "Scelta reversibile?",
                esperoValue = "No: una volta iscritto il TFR resta nel fondo",
                tfrInpsValue = "Sì: puoi decidere di aderire anche in futuro",
            ),
        )

        val faqs = listOf(
            EsperoFaq(
                question = "In parole semplici, cos'è il Fondo Espero?",
                answer = "È il fondo pensione ufficiale del personale della scuola (docenti, ATA, dirigenti). Invece di lasciare il tuo TFR (la liquidazione) fermo all'INPS, lo fai gestire da Espero aggiungendo almeno l'1% del tuo stipendio: in cambio lo Stato ti regala un altro 1% ogni mese e ti fa pagare molte meno tasse.",
            ),
            EsperoFaq(
                question = "Sono precario/supplente: se finisce il contratto perdo i soldi?",
                answer = "No, i soldi restano sempre tuoi! Quando termina la supplenza puoi lasciarli nel fondo (così continuano a maturare anzianità e rendimenti per le supplenze successive o il ruolo) oppure chiedere il riscatto per cessazione del rapporto di lavoro.",
            ),
            EsperoFaq(
                question = "Cos'è il silenzio-assenso di 9 mesi (Accordo ARAN)?",
                answer = "Chi entra di ruolo dal 1° gennaio 2019 in poi riceve dalla scuola un'informativa sul Fondo Espero. Da quella data ha 9 mesi di tempo per scegliere: se non fa nulla, viene iscritto automaticamente al comparto Garanzia. Se invece non vuole aderire, deve comunicare il diniego tramite NoiPA entro i 9 mesi.",
            ),
            EsperoFaq(
                question = "Come mi iscrivo passo passo (o come cambio comparto)?",
                answer = "1) Accedi a NoiPA con SPID o CIE → Servizi → Previdenza → Adesione Fondo Espero.\n2) Scegli la percentuale a tuo carico (minimo 1%) e il comparto (Garanzia, Crescita o Dinamico).\n3) Conferma con OTP: dal mese successivo vedrai la voce sul cedolino e il +1% dell'Amministrazione (se versi almeno l'1%). Potrai cambiare comparto una volta l'anno dall'area riservata fondoespero.it.",
            ),
        )

        val pros = buildList {
            add("Contributo dell'Amministrazione (+1%, se versi almeno l'1%): circa ${formatEuro(employerMatch)}/anno in più che altrimenti perdi.")
            add("Risparmio IRPEF immediato: i versamenti (fino a ${formatEuro(deductionCap)}/anno) abbattono il reddito imponibile (stima ${formatEuro(annualTaxSaving)}/anno al $marginalRate%).")
            add("Tassazione finale agevolata dal 15% fino al 9% (contro almeno il 23% del TFR lasciato in INPS).")
            add("Puoi chiedere anticipi fino al 75% per spese sanitarie gravi o acquisto/ristrutturazione prima casa (dopo 8 anni), o fino al 30% senza motivazione.")
        }

        val cons = buildList {
            if (profile.hiredBefore2001) {
                add(TfsRegimeNote)
            }
            add("Scelta irreversibile: una volta trasferito il TFR al Fondo Espero non puoi riportarlo in INPS.")
            add("Il capitale investito segue i mercati finanziari (il comparto Garanzia riduce il rischio ma rende meno di Crescita/Dinamico).")
            add("Alla pensione puoi ritirare il 100% in capitale solo se la rendita derivante dal 70% del montante è inferiore al 50% dell'assegno sociale; altrimenti fino al 50% in capitale e il resto in rendita.")
            add("Se hai bisogno di liquidità immediata alla cessazione del contratto precario, i tempi di riscatto vanno gestiti con modulo dedicato.")
        }

        return EsperoSimulationResult(
            enrolled = enrolled,
            detectedFromPayslips = detected,
            annualGrossCents = effectiveGross,
            employeePercentBps = employeeBps,
            compartment = profile.compartment,
            yearsToRetirement = years,
            annualEmployeeContributionCents = employeeAnnual,
            annualEmployerFreeMatchCents = employerMatch,
            monthlyEmployeeContributionCents = monthlyEmployee,
            monthlyEmployerFreeMatchCents = monthlyEmployer,
            monthlyTaxSavingCents = monthlyTaxSaving,
            annualTfrQuotaCents = tfrQuota,
            annualTaxSavingCents = annualTaxSaving,
            remainingDeductibleHeadroomCents = remainingHeadroom,
            projectedEsperoNetCents = esperoNet,
            projectedTfrNetCents = tfrNet,
            netAdvantageCents = esperoNet - tfrNet,
            esperoExitTaxPercent = esperoTaxRate,
            tfrExitTaxPercent = tfrTaxRate,
            silentConsentAlert = !enrolled && profile.hiredAfter2019,
            verdict = verdict,
            verdictTitle = verdictTitle,
            verdictReason = verdictReason,
            comparisonRows = comparisonRows,
            faqs = faqs,
            pros = pros,
            cons = cons,
        )
    }

    private fun futureValueAnnuity(annualPayment: Double, rate: Double, years: Int): Double {
        if (years <= 0 || annualPayment <= 0.0) return 0.0
        if (rate <= 0.0) return annualPayment * years
        return annualPayment * (((1.0 + rate).pow(years) - 1.0) / rate)
    }

    private fun formatEuro(cents: Long): String {
        val euros = cents / 100L
        return "$euros €"
    }

    private fun formatPercent(value: Double): String {
        val tenths = (value * 10.0).roundToLong()
        return "${tenths / 10},${tenths % 10}%"
    }
}
