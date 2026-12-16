package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.EsperoCompartment
import com.nunziotech.koradest.core.model.EsperoProfile
import kotlin.math.pow
import kotlin.math.roundToLong

data class EsperoSimulationResult(
    val enrolled: Boolean,
    val detectedFromPayslips: Boolean,
    val annualGrossCents: Long,
    val employeePercentBps: Int,
    val compartment: EsperoCompartment,
    val yearsToRetirement: Int,
    val annualEmployeeContributionCents: Long,
    val annualEmployerFreeMatchCents: Long,
    val annualTfrQuotaCents: Long,
    val annualTaxSavingCents: Long,
    val remainingDeductibleHeadroomCents: Long,
    val projectedEsperoNetCents: Long,
    val projectedTfrNetCents: Long,
    val netAdvantageCents: Long,
    val esperoExitTaxPercent: Double,
    val tfrExitTaxPercent: Int,
    val silentConsentAlert: Boolean,
    val pros: List<String>,
    val cons: List<String>,
)

/**
 * Personalized simulator comparing Fondo Espero (previdenza complementare scuola,
 * D.Lgs. 252/2005 & Accordo ARAN 16/11/2023) against leaving TFR in INPS.
 */
object FondoEsperoSimulator {

    private const val EmployerMatchBps = 100 // 1% gratuito a carico dello Stato (ARAN)
    private const val TfrRate = 0.0691 // 6,91% della retribuzione utile TFR
    private const val TfrAnnualRevaluation = 0.026 // 1,5% + 75% ISTAT medio storico (~2,6%)

    fun simulate(
        annualGrossCents: Long,
        payslipEsperoAnnualCents: Long,
        profile: EsperoProfile,
        taxYear: Int,
    ): EsperoSimulationResult {
        val detected = payslipEsperoAnnualCents > 0L
        val enrolled = profile.enrolled ?: detected
        val gross = annualGrossCents.coerceAtLeast(0L)
        val effectiveGross = if (gross > 0L) gross else 2_400_000L // fallback €24.000 per simulazione indicativa
        val employeeBps = profile.employeePercentBps.coerceIn(100, 1000)
        val years = profile.yearsToRetirement.coerceIn(1, 40)

        val employeeAnnual = if (detected && profile.enrolled == null) {
            payslipEsperoAnnualCents
        } else {
            (effectiveGross * employeeBps) / 10_000L
        }
        val employerMatch = (effectiveGross * EmployerMatchBps) / 10_000L
        val tfrQuota = (effectiveGross * TfrRate).roundToLong()

        val deductibleNow = (employeeAnnual + employerMatch).coerceAtMost(FiscalRules.FondoEsperoDeductibleCapCents)
        val marginalRate = FiscalRules.marginalRatePercent(effectiveGross, taxYear)
        val annualTaxSaving = (deductibleNow * marginalRate) / 100L
        val remainingHeadroom = (FiscalRules.FondoEsperoDeductibleCapCents - deductibleNow).coerceAtLeast(0L)

        val esperoReturn = when (profile.compartment) {
            EsperoCompartment.GARANZIA -> 0.023
            EsperoCompartment.CRESCITA -> 0.042
            EsperoCompartment.DINAMICO -> 0.052
        }

        // Future value of annual contributions (annuity formula)
        val totalEsperoAnnual = employeeAnnual + employerMatch + tfrQuota
        val esperoGrossFuture = futureValueAnnuity(totalEsperoAnnual.toDouble(), esperoReturn, years)
        val tfrGrossFuture = futureValueAnnuity(tfrQuota.toDouble(), TfrAnnualRevaluation, years)

        // Taxation at retirement:
        // - Fondo Espero: 15% reduced by 0.3% per year after year 15 down to 9% (D.Lgs. 252/2005)
        // - TFR in INPS: separate IRPEF taxation (at least 23%, often 25%-27%)
        val esperoTaxRate = (15.0 - ((years - 15).coerceAtLeast(0) * 0.3)).coerceAtLeast(9.0)
        val tfrTaxRate = maxOf(23, marginalRate)

        val esperoNet = (esperoGrossFuture * (1.0 - esperoTaxRate / 100.0)).roundToLong() +
            (annualTaxSaving * years)
        val tfrNet = (tfrGrossFuture * (1.0 - tfrTaxRate / 100.0)).roundToLong()

        val pros = buildList {
            add("Contributo gratuito dello Stato (+1%): circa ${formatEuro(employerMatch)}/anno in più che altrimenti perdi.")
            add("Risparmio IRPEF immediato: i versamenti (fino a 5.164,57 €/anno) abbattono il reddito imponibile (stima ${formatEuro(annualTaxSaving)}/anno al $marginalRate%).")
            add("Tassazione finale agevolata dal 15% fino al 9% (contro almeno il 23% del TFR lasciato in INPS).")
            add("Puoi chiedere anticipi fino al 75% per spese sanitarie gravi o acquisto/ristrutturazione prima casa (dopo 8 anni), o fino al 30% senza motivazione.")
        }

        val cons = buildList {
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
            annualTfrQuotaCents = tfrQuota,
            annualTaxSavingCents = annualTaxSaving,
            remainingDeductibleHeadroomCents = remainingHeadroom,
            projectedEsperoNetCents = esperoNet,
            projectedTfrNetCents = tfrNet,
            netAdvantageCents = esperoNet - tfrNet,
            esperoExitTaxPercent = esperoTaxRate,
            tfrExitTaxPercent = tfrTaxRate,
            silentConsentAlert = !enrolled && profile.hiredAfter2019,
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
}
