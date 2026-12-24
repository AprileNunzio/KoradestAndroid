package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContributionFund
import com.nunziotech.koradest.core.model.ContributionPeriod
import com.nunziotech.koradest.core.model.PensionGender
import com.nunziotech.koradest.core.model.PensionProfile
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class PensionServiceInput(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val annualGrossCents: Long,
    val label: String = "Servizio scuola (ex-INPDAP)",
)

enum class PensionSolidity(val label: String) {
    ALTA("Alta"),
    MEDIA("Media"),
    ATTENZIONE("Da rafforzare"),
}

data class FundBreakdown(
    val fund: ContributionFund,
    val rawWeeks: Int,
    val estimatedMontanteCents: Long,
)

data class PensionScenario(
    val id: String,
    val title: String,
    val channelLabel: String,
    val retirementDate: LocalDate,
    val retirementAgeYears: Int,
    val totalContributionYears: Double,
    val estimatedMonthlyGrossCents: Long,
    val estimatedMonthlyNetCents: Long,
    val replacementRatePercent: Double,
    val probabilityLabel: String,
    val note: String,
)

data class DegreeRedemptionEstimate(
    val years: Int,
    val facilitatedGrossCostCents: Long,
    val facilitatedNetAfterIrpefCents: Long,
    val ordinaryGrossCostCents: Long,
    val ordinaryNetAfterIrpefCents: Long,
    val recommendation: String,
)

data class PensionSimulationReport(
    val missingBirthDate: Boolean,
    val currentAgeYears: Int,
    val isPureContributory: Boolean,
    val effectiveWeeksForRight: Int,
    val effectiveYearsForRight: Double,
    val rawTotalWeeksAcrossFunds: Int,
    val overlappingWeeks: Int,
    val distinctActiveFundsCount: Int,
    val fundBreakdowns: List<FundBreakdown>,
    val multiFundAdvice: String?,
    val accruedMontanteCents: Long,
    val currentMonthlyNetSalaryCents: Long,
    val baseScenario: PensionScenario,
    val scenarios: List<PensionScenario>,
    val monthlyPensionGapCents: Long,
    val solidity: PensionSolidity,
    val soliditySummary: String,
    val degreeRedemption: DegreeRedemptionEstimate,
)

object PensionSimulatorEngine {

    private const val WeeksPerYear = 52
    private const val EmployeeContributionRate = 0.33
    private const val GestioneSeparataRate = 0.25
    private const val ProfessionalFundRate = 0.15
    private const val RealGdpRevaluationRate = 0.015
    private const val FacilitatedRedemptionAnnualCents = 607_700L // ~6.077 €/anno (valore indicativo 2025/2026)
    private const val AssegnoSocialeMonthlyCents = 53_869L // ~538,69 €/mese (indicativo)

    private val TransformationTable = listOf(
        57 to 0.04204,
        58 to 0.04304,
        59 to 0.04408,
        60 to 0.04515,
        61 to 0.04628,
        62 to 0.04744,
        63 to 0.04867,
        64 to 0.05088,
        65 to 0.05220,
        66 to 0.05431,
        67 to 0.05608,
        68 to 0.05819,
        69 to 0.06046,
        70 to 0.06284,
        71 to 0.06510,
    )

    fun simulate(
        birthDate: LocalDate?,
        profile: PensionProfile,
        publicServices: List<PensionServiceInput>,
        currentAnnualGrossCents: Long,
        currentMonthlyNetSalaryCents: Long,
        isFixedTerm: Boolean,
        childrenCount: Int,
        taxYear: Int,
        today: LocalDate = LocalDate.now(),
    ): PensionSimulationReport {
        val missingBirthDate = birthDate == null
        val effectiveBirthDate = birthDate ?: today.minusYears(38)
        val currentAge = Period.between(effectiveBirthDate, today).years.coerceAtLeast(18)
        val effectiveGross = currentAnnualGrossCents.coerceAtLeast(1_800_000L)
        val effectiveNetMonthly = if (currentMonthlyNetSalaryCents > 0L) {
            currentMonthlyNetSalaryCents
        } else {
            estimateMonthlyNetFromGross(effectiveGross, taxYear)
        }

        // Convert public services into ContributionPeriod items
        val publicPeriods = publicServices.mapIndexed { idx, svc ->
            val end = if (svc.endDate.isAfter(today)) today else svc.endDate
            val days = if (end.isBefore(svc.startDate)) 0L else ChronoUnit.DAYS.between(svc.startDate, end) + 1L
            val weeks = ((days / 7.0).roundToInt()).coerceAtLeast(if (days > 0) 1 else 0)
            ContributionPeriod(
                id = "auto_pub_$idx",
                startDate = svc.startDate,
                endDate = end,
                fund = ContributionFund.PUBBLICO_INPDAP,
                weeks = weeks,
                annualGrossCents = svc.annualGrossCents.takeIf { it > 0L } ?: effectiveGross,
                label = svc.label,
            )
        }

        val allPeriods = publicPeriods + profile.extraPeriods

        // Separate calendar periods vs degree redemption (which adds non-overlapping years)
        val calendarPeriods = allPeriods.filter { it.fund != ContributionFund.RISCATTO_LAUREA }
        val redemptionPeriods = allPeriods.filter { it.fund == ContributionFund.RISCATTO_LAUREA }

        val rawCalendarWeeks = calendarPeriods.sumOf { it.weeks.coerceAtLeast(0) }
        val mergedCalendarWeeks = computeMergedWeeks(calendarPeriods)
        val overlappingWeeks = (rawCalendarWeeks - mergedCalendarWeeks).coerceAtLeast(0)

        val redeemedWeeks = (redemptionPeriods.sumOf { it.weeks.coerceAtLeast(0) } +
            (profile.degreeYearsToRedeem.coerceIn(0, 6) * WeeksPerYear))
        val effectiveWeeks = mergedCalendarWeeks + redeemedWeeks
        val effectiveYears = effectiveWeeks.toDouble() / WeeksPerYear.toDouble()

        // Fund breakdowns & accrued montante
        val fundBreakdowns = ContributionFund.entries.mapNotNull { fund ->
            val matching = allPeriods.filter { it.fund == fund }
            if (matching.isEmpty()) return@mapNotNull null
            val rawW = matching.sumOf { it.weeks.coerceAtLeast(0) }
            val montante = matching.sumOf { p ->
                val yrs = p.weeks.toDouble() / WeeksPerYear.toDouble()
                val baseGross = if (p.annualGrossCents > 0L) p.annualGrossCents else effectiveGross
                val rate = contributionRateFor(p.fund)
                val yearsAgo = ChronoUnit.DAYS.between(p.endDate, today).coerceAtLeast(0L) / 365.25
                val rawContribution = baseGross * yrs * rate
                (rawContribution * (1.0 + RealGdpRevaluationRate).pow(yearsAgo)).roundToLong()
            }
            FundBreakdown(fund = fund, rawWeeks = rawW, estimatedMontanteCents = montante)
        }

        val distinctActiveFunds = fundBreakdowns
            .map { it.fund }
            .filter {
                it == ContributionFund.PUBBLICO_INPDAP ||
                    it == ContributionFund.PRIVATO_FPLD ||
                    it == ContributionFund.GESTIONE_SEPARATA ||
                    it == ContributionFund.CASSA_PROFESSIONALE
            }
            .distinct()
            .size

        val hasCassa = fundBreakdowns.any { it.fund == ContributionFund.CASSA_PROFESSIONALE }
        val multiFundAdvice = when {
            distinctActiveFunds >= 2 && hasCassa ->
                "Hai contributi in $distinctActiveFunds gestioni inclusa una Cassa Professionale: il Cumulo gratuito (L. 232/2016) ti permette di sommare gli anni per il diritto senza pagare costose ricongiunzioni. Le settimane sovrapposte contano 1 volta per gli anni, ma i versamenti aumentano l'importo finale."
            distinctActiveFunds >= 2 ->
                "Hai contributi in $distinctActiveFunds gestioni INPS diverse (es. Privato + Pubblico/Gestione Separata): valuta il Cumulo gratuito invece della ricongiunzione onerosa per sommare tutti gli anni senza costi."
            overlappingWeeks > 4 ->
                "Rilevate $overlappingWeeks settimane sovrapposte (doppio lavoro): per l'INPS contano una sola volta per raggiungere gli anni di pensione, ma entrambi i versamenti aumentano il tuo montante."
            else -> null
        }

        val computedMontante = fundBreakdowns.sumOf { it.estimatedMontanteCents }
        val accruedMontante = profile.manualAccruedMontanteCents?.takeIf { it > 0L } ?: computedMontante
        val isPureContributory = !profile.startedBefore1996

        val baseScenario = buildScenario(
            id = "base",
            title = "Scenario Base (ISTAT)",
            birthDate = effectiveBirthDate,
            gender = profile.gender,
            isPureContributory = isPureContributory,
            currentEffectiveYears = effectiveYears,
            accruedMontanteCents = accruedMontante,
            annualGrossCents = effectiveGross,
            currentMonthlyNetCents = effectiveNetMonthly,
            lifeExpectancyExtraMonths = if (currentAge < 55) 6 else 3,
            annualContinuityFactor = if (isFixedTerm) 0.90 else 1.0,
            childrenCount = childrenCount,
            taxYear = taxYear,
            today = today,
            probabilityLabel = "Scenario più probabile",
            note = "Include un moderato adeguamento alla speranza di vita ISTAT e continuità coerente col tuo contratto.",
        )

        val optimisticScenario = buildScenario(
            id = "optimistic",
            title = "Scenario Ottimistico",
            birthDate = effectiveBirthDate,
            gender = profile.gender,
            isPureContributory = isPureContributory,
            currentEffectiveYears = effectiveYears,
            accruedMontanteCents = accruedMontante,
            annualGrossCents = effectiveGross,
            currentMonthlyNetCents = effectiveNetMonthly,
            lifeExpectancyExtraMonths = 0,
            annualContinuityFactor = 1.0,
            childrenCount = childrenCount,
            taxYear = taxYear,
            today = today,
            probabilityLabel = "Se continuità 100% e regole invariate",
            note = "Nessun buco contributivo futuro e requisiti bloccati ai valori attuali.",
        )

        val prudentialScenario = buildScenario(
            id = "prudential",
            title = "Scenario Prudenziale",
            birthDate = effectiveBirthDate,
            gender = profile.gender,
            isPureContributory = isPureContributory,
            currentEffectiveYears = effectiveYears,
            accruedMontanteCents = accruedMontante,
            annualGrossCents = effectiveGross,
            currentMonthlyNetCents = effectiveNetMonthly,
            lifeExpectancyExtraMonths = 18,
            annualContinuityFactor = if (isFixedTerm) 0.80 else 0.95,
            childrenCount = childrenCount,
            taxYear = taxYear,
            today = today,
            probabilityLabel = "Stress test (+18 mesi ISTAT / buchi)",
            note = "Simula futuri aumenti dell'età pensionabile e possibili interruzioni contributive da precariato.",
        )

        val gap = (effectiveNetMonthly - baseScenario.estimatedMonthlyNetCents).coerceAtLeast(0L)
        val (solidity, soliditySummary) = when {
            baseScenario.replacementRatePercent >= 70.0 && !isFixedTerm ->
                PensionSolidity.ALTA to "Tasso di sostituzione solido (${baseScenario.replacementRatePercent.roundToInt()}%). Continua a monitorare gli scatti e l'eventuale adesione a Fondo Espero."
            baseScenario.replacementRatePercent >= 58.0 ->
                PensionSolidity.MEDIA to "Gap pensionistico stimato di ${formatEuro(gap)}/mese. Fondo Espero (+1% Stato) è la leva più efficiente per colmare la differenza."
            else ->
                PensionSolidity.ATTENZIONE to "Rischio pensione bassa (${baseScenario.replacementRatePercent.roundToInt()}% dell'ultimo netto, gap ${formatEuro(gap)}/mese). Evita buchi contributivi e valuta Fondo Espero."
        }

        val redemptionYears = profile.degreeYearsToRedeem.takeIf { it > 0 } ?: 4
        val marginalRate = FiscalRules.marginalRatePercent(effectiveGross, taxYear)
        val facGross = FacilitatedRedemptionAnnualCents * redemptionYears
        val facNet = (facGross * (1.0 - marginalRate / 100.0)).roundToLong()
        val ordGross = (effectiveGross * EmployeeContributionRate * redemptionYears).roundToLong()
        val ordNet = (ordGross * (1.0 - marginalRate / 100.0)).roundToLong()
        val redemptionRec = if (isPureContributory) {
            "Con il riscatto agevolato spendi ~${formatEuro(facNet)} netti (dopo sconto IRPEF $marginalRate%) per $redemptionYears anni: utile solo se ti avvicina davvero all'anticipata; altrimenti versare lo stesso importo su Fondo Espero rende di più."
        } else {
            "Con anzianità pre-1996 il riscatto può incidere sulla quota retributiva ma il costo ordinario è elevato (~${formatEuro(ordNet)} netti). Confronta sempre il rientro con un patronato."
        }

        return PensionSimulationReport(
            missingBirthDate = missingBirthDate,
            currentAgeYears = currentAge,
            isPureContributory = isPureContributory,
            effectiveWeeksForRight = effectiveWeeks,
            effectiveYearsForRight = effectiveYears,
            rawTotalWeeksAcrossFunds = rawCalendarWeeks + redeemedWeeks,
            overlappingWeeks = overlappingWeeks,
            distinctActiveFundsCount = distinctActiveFunds,
            fundBreakdowns = fundBreakdowns,
            multiFundAdvice = multiFundAdvice,
            accruedMontanteCents = accruedMontante,
            currentMonthlyNetSalaryCents = effectiveNetMonthly,
            baseScenario = baseScenario,
            scenarios = listOf(optimisticScenario, baseScenario, prudentialScenario),
            monthlyPensionGapCents = gap,
            solidity = solidity,
            soliditySummary = soliditySummary,
            degreeRedemption = DegreeRedemptionEstimate(
                years = redemptionYears,
                facilitatedGrossCostCents = facGross,
                facilitatedNetAfterIrpefCents = facNet,
                ordinaryGrossCostCents = ordGross,
                ordinaryNetAfterIrpefCents = ordNet,
                recommendation = redemptionRec,
            ),
        )
    }

    private fun buildScenario(
        id: String,
        title: String,
        birthDate: LocalDate,
        gender: PensionGender,
        isPureContributory: Boolean,
        currentEffectiveYears: Double,
        accruedMontanteCents: Long,
        annualGrossCents: Long,
        currentMonthlyNetCents: Long,
        lifeExpectancyExtraMonths: Int,
        annualContinuityFactor: Double,
        childrenCount: Int,
        taxYear: Int,
        today: LocalDate,
        probabilityLabel: String,
        note: String,
    ): PensionScenario {
        // 1. Old age: 67y + ISTAT months, min 20y contributions
        val oldAgeByAge = birthDate.plusYears(67).plusMonths(lifeExpectancyExtraMonths.toLong())
        val yearsNeededFor20 = (20.0 - currentEffectiveYears).coerceAtLeast(0.0) / annualContinuityFactor
        val oldAgeByContrib = today.plusMonths((yearsNeededFor20 * 12.0).roundToLong())
        val oldAgeDate = maxOf(oldAgeByAge, oldAgeByContrib, today.plusMonths(1))

        // 2. Early ordinary: 42y 10m (M) / 41y 10m (F) + ISTAT months + 3m window
        val earlyTargetYears = if (gender == PensionGender.MALE) 42.0 + (10.0 / 12.0) else 41.0 + (10.0 / 12.0)
        val earlyTargetWithIstat = earlyTargetYears + (lifeExpectancyExtraMonths / 12.0)
        val yearsToEarly = (earlyTargetWithIstat - currentEffectiveYears).coerceAtLeast(0.0) / annualContinuityFactor
        val earlyOrdinaryDate = maxOf(
            today.plusMonths((yearsToEarly * 12.0).roundToLong() + 3L),
            today.plusMonths(1),
        )

        // 3. Early contributory (64y, post-1995, >= 20y/25y and threshold check)
        var earlyContribDate: LocalDate? = null
        if (isPureContributory) {
            val age64Date = birthDate.plusYears(64).plusMonths(lifeExpectancyExtraMonths.toLong())
            if (age64Date.isBefore(oldAgeDate) && age64Date.isBefore(earlyOrdinaryDate)) {
                val yrsFromNow = (ChronoUnit.DAYS.between(today, age64Date).coerceAtLeast(0L) / 365.25)
                val projectedYears = currentEffectiveYears + yrsFromNow * annualContinuityFactor
                val minYearsRequired = if (age64Date.year >= 2030) 25.0 else 20.0
                if (projectedYears >= minYearsRequired) {
                    val projMontante = projectMontante(accruedMontanteCents, annualGrossCents, yrsFromNow, annualContinuityFactor)
                    val coeff = transformationCoeff(64)
                    val monthlyGross = ((projMontante * coeff) / 13.0).roundToLong()
                    val thresholdMult = when {
                        childrenCount >= 2 -> 2.6
                        childrenCount == 1 -> 2.8
                        else -> 3.0
                    }
                    if (monthlyGross >= (AssegnoSocialeMonthlyCents * thresholdMult).roundToLong()) {
                        earlyContribDate = age64Date
                    }
                }
            }
        }

        val (bestDate, channelLabel) = listOfNotNull(
            earlyContribDate?.let { it to "Anticipata Contributiva (64 anni)" },
            earlyOrdinaryDate to "Anticipata Ordinaria (${if (gender == PensionGender.MALE) "42a 10m" else "41a 10m"})",
            oldAgeDate to "Vecchiaia (67 anni)",
        ).minBy { it.first }

        val yearsToExit = (ChronoUnit.DAYS.between(today, bestDate).coerceAtLeast(0L) / 365.25)
        val exitAge = Period.between(birthDate, bestDate).years.coerceIn(57, 71)
        val totalYears = currentEffectiveYears + yearsToExit * annualContinuityFactor
        val finalMontante = projectMontante(accruedMontanteCents, annualGrossCents, yearsToExit, annualContinuityFactor)
        val coeff = transformationCoeff(exitAge)
        val annualGrossPension = (finalMontante * coeff).roundToLong()
        val monthlyGrossPension = annualGrossPension / 13L
        val annualIrpef = FiscalRules.netIrpefCents(annualGrossPension, taxYear)
        val annualSurtax = (annualGrossPension * 0.018).roundToLong()
        val monthlyNetPension = ((annualGrossPension - annualIrpef - annualSurtax).coerceAtLeast(0L)) / 13L
        val replacement = if (currentMonthlyNetCents > 0L) {
            (monthlyNetPension.toDouble() / currentMonthlyNetCents.toDouble()) * 100.0
        } else {
            0.0
        }

        return PensionScenario(
            id = id,
            title = title,
            channelLabel = channelLabel,
            retirementDate = bestDate,
            retirementAgeYears = exitAge,
            totalContributionYears = totalYears,
            estimatedMonthlyGrossCents = monthlyGrossPension,
            estimatedMonthlyNetCents = monthlyNetPension,
            replacementRatePercent = replacement.coerceIn(0.0, 120.0),
            probabilityLabel = probabilityLabel,
            note = note,
        )
    }

    private fun projectMontante(
        accruedMontanteCents: Long,
        annualGrossCents: Long,
        yearsToExit: Double,
        continuityFactor: Double,
    ): Double {
        val futureAccrued = accruedMontanteCents * (1.0 + RealGdpRevaluationRate).pow(yearsToExit)
        val annualContribution = annualGrossCents * EmployeeContributionRate * continuityFactor
        val futureStream = if (yearsToExit <= 0.0) {
            0.0
        } else {
            annualContribution * (((1.0 + RealGdpRevaluationRate).pow(yearsToExit) - 1.0) / RealGdpRevaluationRate)
        }
        return futureAccrued + futureStream
    }

    private fun computeMergedWeeks(periods: List<ContributionPeriod>): Int {
        val valid = periods.filter { !it.endDate.isBefore(it.startDate) }.sortedBy { it.startDate }
        if (valid.isEmpty()) return 0
        val merged = mutableListOf<Pair<LocalDate, LocalDate>>()
        var curStart = valid.first().startDate
        var curEnd = valid.first().endDate
        for (i in 1 until valid.size) {
            val next = valid[i]
            if (!next.startDate.isAfter(curEnd.plusDays(1))) {
                if (next.endDate.isAfter(curEnd)) curEnd = next.endDate
            } else {
                merged += curStart to curEnd
                curStart = next.startDate
                curEnd = next.endDate
            }
        }
        merged += curStart to curEnd
        val totalDays = merged.sumOf { (s, e) -> ChronoUnit.DAYS.between(s, e) + 1L }
        return (totalDays / 7.0).roundToInt()
    }

    private fun contributionRateFor(fund: ContributionFund): Double = when (fund) {
        ContributionFund.PUBBLICO_INPDAP,
        ContributionFund.PRIVATO_FPLD,
        ContributionFund.FIGURATIVI_NASPI,
        ContributionFund.RISCATTO_LAUREA,
        -> EmployeeContributionRate
        ContributionFund.GESTIONE_SEPARATA -> GestioneSeparataRate
        ContributionFund.CASSA_PROFESSIONALE -> ProfessionalFundRate
    }

    private fun transformationCoeff(age: Int): Double {
        val clamped = age.coerceIn(TransformationTable.first().first, TransformationTable.last().first)
        return TransformationTable.firstOrNull { it.first == clamped }?.second ?: 0.05608
    }

    private fun estimateMonthlyNetFromGross(annualGrossCents: Long, taxYear: Int): Long {
        val inps = (annualGrossCents * 0.0915).roundToLong()
        val taxable = (annualGrossCents - inps).coerceAtLeast(0L)
        val irpef = FiscalRules.netIrpefCents(taxable, taxYear)
        val surtax = (taxable * 0.02).roundToLong()
        return ((taxable - irpef - surtax).coerceAtLeast(0L)) / 13L
    }

    private fun formatEuro(cents: Long): String {
        val euros = cents / 100
        return "$euros €"
    }
}
