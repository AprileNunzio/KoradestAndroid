package com.nunziotech.koradest.ui.genitori

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class PregnancyProgress(
    val week: Int,
    val dayOfWeek: Int,
    val trimester: Int,
    val daysElapsed: Int,
    val daysRemaining: Int,
    val progressFraction: Float,
    val isPastDue: Boolean,
)

data class MaternityTimeline(
    val dueDate: LocalDate,
    val maternityStart: LocalDate,
    val maternityEnd: LocalDate,
    val flexibilityRequestBy: LocalDate,
    val paternityWindowStart: LocalDate,
    val paternityWindowEnd: LocalDate,
    val auuEligibleFrom: LocalDate,
    val parentalLeaveMaxEnd: LocalDate,
)

data class ParentalLeaveBreakdown(
    val totalDays: Int,
    val daysAt100: Int,
    val daysAt80: Int,
    val daysAt30: Int,
    val daysAt0: Int,
    val accruesLeaveAnd13th: Boolean,
    val summaryNote: String,
)

object GenitoriCalculators {

    private const val TotalPregnancyDays = 280
    private const val PositiveTestOffsetDays = 28

    fun dueDateFromLastPeriod(lastPeriod: LocalDate): LocalDate = lastPeriod.plusDays(TotalPregnancyDays.toLong())

    fun dueDateFromPositiveTest(testDate: LocalDate): LocalDate =
        testDate.plusDays((TotalPregnancyDays - PositiveTestOffsetDays).toLong())

    fun calculatePregnancyProgress(dueDate: LocalDate, today: LocalDate = LocalDate.now()): PregnancyProgress {
        val conceptionStart = dueDate.minusDays(TotalPregnancyDays.toLong())
        val rawElapsed = ChronoUnit.DAYS.between(conceptionStart, today).toInt()
        val daysElapsed = rawElapsed.coerceIn(0, 294)
        val week = (daysElapsed / 7).coerceIn(1, 42)
        val dayOfWeek = (daysElapsed % 7).coerceIn(0, 6)
        val daysRemaining = ChronoUnit.DAYS.between(today, dueDate).toInt()
        val trimester = when {
            week <= 13 -> 1
            week <= 27 -> 2
            else -> 3
        }
        val fraction = (daysElapsed.toFloat() / TotalPregnancyDays.toFloat()).coerceIn(0f, 1f)
        return PregnancyProgress(
            week = week,
            dayOfWeek = dayOfWeek,
            trimester = trimester,
            daysElapsed = daysElapsed,
            daysRemaining = daysRemaining,
            progressFraction = fraction,
            isPastDue = today.isAfter(dueDate),
        )
    }

    fun calculateTimeline(
        dueDate: LocalDate,
        formula: MaternityFormula,
    ): MaternityTimeline {
        val maternityStart = dueDate.minusMonths(formula.beforeMonths.toLong())
        val maternityEnd = dueDate.plusMonths(formula.afterMonths.toLong())
        val flexibilityRequestBy = dueDate.minusMonths(2).minusDays(7)
        val paternityStart = dueDate.minusMonths(2)
        val paternityEnd = dueDate.plusMonths(5)
        val auuStart = dueDate.minusMonths(2)
        val parentalEnd = dueDate.plusYears(12)
        return MaternityTimeline(
            dueDate = dueDate,
            maternityStart = maternityStart,
            maternityEnd = maternityEnd,
            flexibilityRequestBy = flexibilityRequestBy,
            paternityWindowStart = paternityStart,
            paternityWindowEnd = paternityEnd,
            auuEligibleFrom = auuStart,
            parentalLeaveMaxEnd = parentalEnd,
        )
    }

    fun calculateParentalLeavePay(
        daysRequested: Int,
        childUnderSix: Boolean,
        alreadyUsedFullPayDays: Int,
        alreadyUsed80Days: Int,
        alreadyUsedTotalParentalDays: Int,
    ): ParentalLeaveBreakdown {
        val safeDays = daysRequested.coerceAtLeast(0)
        val remaining100 = (30 - alreadyUsedFullPayDays.coerceAtLeast(0)).coerceAtLeast(0)
        val days100 = minOf(safeDays, remaining100)
        var left = safeDays - days100

        // Legge di Bilancio 2024/2025: fino a 3 mesi (90 giorni) all'80% entro i 6 anni del figlio.
        // Nella scuola i primi 30 gg al 100% si coordinano con i 90 gg all'80%: restano fino a 60 gg aggiuntivi all'80%
        // (o fino a 90 gg complessivi a seconda della fruizione tra i due genitori).
        val max80Cap = if (childUnderSix) 90 else 0
        val remaining80 = (max80Cap - alreadyUsed80Days.coerceAtLeast(0)).coerceAtLeast(0)
        val days80 = minOf(left, remaining80)
        left -= days80

        // Fino a 9 mesi complessivi (270 giorni) coperti al 30% (tra 100%, 80% e 30%).
        val usedTotal = alreadyUsedTotalParentalDays.coerceAtLeast(0)
        val remaining30Cap = (270 - usedTotal - days100 - days80).coerceAtLeast(0)
        val days30 = minOf(left, remaining30Cap)
        left -= days30

        val days0 = left.coerceAtLeast(0)
        val summary = buildString {
            if (days100 > 0) append("$days100 gg al 100% (CCNL Scuola, ferie e 13ª intere). ")
            if (days80 > 0) append("$days80 gg all'80% (Legge di Bilancio entro 6° anno). ")
            if (days30 > 0) append("$days30 gg al 30% (D.Lgs. 151/2001). ")
            if (days0 > 0) append("$days0 gg non retribuiti (salvo reddito sotto soglia INPS).")
        }.trim().ifBlank { "Inserisci il numero di giorni per calcolare il trattamento economico." }

        return ParentalLeaveBreakdown(
            totalDays = safeDays,
            daysAt100 = days100,
            daysAt80 = days80,
            daysAt30 = days30,
            daysAt0 = days0,
            accruesLeaveAnd13th = days100 > 0 && days80 == 0 && days30 == 0 && days0 == 0,
            summaryNote = summary,
        )
    }

    fun estimateBenefits(input: MoneyEstimateInput): MoneyEstimateResult {
        val baseAuuPerChildCents = when (input.iseeBracket) {
            IseeBracket.UNDER_17K -> 20_100L
            IseeBracket.FROM_17K_TO_25K -> 16_500L
            IseeBracket.FROM_25K_TO_40K -> 11_500L
            IseeBracket.OVER_40K_OR_NONE -> 5_750L
        }
        val childCount = input.childrenCount.coerceAtLeast(1)
        val thirdPlusCount = (childCount - 2).coerceAtLeast(0)
        val thirdPlusBonusPerChildCents = when (input.iseeBracket) {
            IseeBracket.UNDER_17K -> 9_700L
            IseeBracket.FROM_17K_TO_25K -> 7_500L
            IseeBracket.FROM_25K_TO_40K -> 4_800L
            IseeBracket.OVER_40K_OR_NONE -> 1_750L
        }
        val fourPlusFlatBonusMonthly = if (childCount >= 4) 15_000L else 0L // 150 EUR/mese fissi nuclei 4+ figli
        val disabilityMonthlyCents = input.disabledChildrenCount.coerceAtLeast(0) * 11_900L // maggiorazione media disabilità
        val youngMotherCents = if (input.motherUnder21) 2_300L * childCount else 0L
        val twoEarnersCents = if (input.bothParentsWorking && input.iseeBracket != IseeBracket.OVER_40K_OR_NONE) {
            val perChild = when (input.iseeBracket) {
                IseeBracket.UNDER_17K -> 3_400L
                IseeBracket.FROM_17K_TO_25K -> 2_600L
                IseeBracket.FROM_25K_TO_40K -> 1_500L
                IseeBracket.OVER_40K_OR_NONE -> 0L
            }
            perChild * childCount
        } else {
            0L
        }
        val auuMonthlyTotal = (baseAuuPerChildCents * childCount) +
            (thirdPlusBonusPerChildCents * thirdPlusCount) +
            fourPlusFlatBonusMonthly +
            disabilityMonthlyCents +
            youngMotherCents +
            twoEarnersCents
        val auuAnnualTotal = auuMonthlyTotal * 12L

        val bonusNuoviNati = if (input.isBorn2025OrLater && input.iseeBracket != IseeBracket.OVER_40K_OR_NONE) {
            100_000L // 1.000 EUR una tantum per nuovo nato
        } else {
            0L
        }

        val nurseryCount = if (input.attendsNursery) input.nurseryChildrenCount.coerceAtLeast(1) else 0
        val perChildNursery = when {
            input.isBorn2025OrLater && input.iseeBracket != IseeBracket.OVER_40K_OR_NONE -> 360_000L
            input.iseeBracket == IseeBracket.UNDER_17K || input.iseeBracket == IseeBracket.FROM_17K_TO_25K -> 300_000L
            input.iseeBracket == IseeBracket.FROM_25K_TO_40K -> 250_000L
            else -> 150_000L
        }
        val bonusNidoAnnual = nurseryCount * perChildNursery

        val bonusMammeNote = when {
            childCount >= 3 && input.contractKind == SchoolContractKind.TI ->
                "Nucleo 3+ figli a TI: diritto pieno all'esonero contributivo / Bonus Mamme Lavoratrici fino ai 18 anni del figlio più piccolo!"
            childCount >= 2 && input.contractKind == SchoolContractKind.TI ->
                "Con 2 figli a TI: accesso al Bonus / Decontribuzione Mamme Lavoratrici (verifica soglia reddito 40.000 € nella Legge di Bilancio vigente)."
            childCount >= 2 ->
                "Con 2+ figli e contratto a termine: verifica l'estensione del Bonus Mamme annuale prevista dalla Legge di Bilancio."
            else ->
                "Il Bonus / Decontribuzione Mamme Lavoratrici richiede almeno 2 figli (3+ figli per copertura estesa fino a 18 anni)."
        }

        val extraDiscountsAndRights = buildList {
            if (childCount >= 3) {
                add("Nucleo Numeroso (3+ figli): soglia ISEE Bonus Sociale Luce/Gas/Acqua ARERA elevata fino a 20.000 €!")
                add("Sconti trasporti, TARI/mensa comunale, musei e Carta Famiglia / agevolazioni treni per famiglie con 3+ figli.")
            }
            if (childCount >= 4) {
                add("Maggiorazione forfettaria Assegno Unico +150 €/mese per nuclei con 4 o più figli.")
            }
            if (input.disabledChildrenCount > 0) {
                add("Legge 104 / Disabilità: 3 giorni/mese permessi al 100%, congedo straordinario biennale retribuito, prolungamento parentale fino a 3 anni, priorità assoluta mobilità scuola e maggiorazioni AUU.")
            }
            if (input.isOutOfRegion) {
                add("Fuori Regione: diritto a Domicilio Sanitario Temporaneo ASL (scelta pediatra/ginecologo senza cambiare residenza), precedenza in Assegnazione Provvisoria / Mobilità scuola con figlio < 1 anno (e punteggio extra per ogni figlio minore), più detrazione IRPEF 19% affitto/abbonamenti trasporto.")
            }
        }

        val dailyGross100 = (input.monthlyGrossCents.coerceAtLeast(100_000L)) / 30L
        val daily80 = (dailyGross100 * 80L) / 100L
        val daily30 = (dailyGross100 * 30L) / 100L

        return MoneyEstimateResult(
            auuMonthlyCents = auuMonthlyTotal,
            auuAnnualCents = auuAnnualTotal,
            bonusNuoviNatiCents = bonusNuoviNati,
            bonusNidoAnnualCents = bonusNidoAnnual,
            bonusMammeNote = bonusMammeNote,
            dailyPay100Cents = dailyGross100,
            dailyPay80Cents = daily80,
            dailyPay30Cents = daily30,
            totalFirstYearBenefitsCents = auuAnnualTotal + bonusNuoviNati + bonusNidoAnnual,
            extraDiscountsAndRights = extraDiscountsAndRights,
        )
    }
}

enum class IseeBracket(val label: String) {
    UNDER_17K("ISEE fino a 17.200 €"),
    FROM_17K_TO_25K("ISEE 17.200 – 25.000 €"),
    FROM_25K_TO_40K("ISEE 25.000 – 40.000 €"),
    OVER_40K_OR_NONE("Oltre 40.000 € / No ISEE"),
}

data class MoneyEstimateInput(
    val iseeBracket: IseeBracket,
    val childrenCount: Int,
    val disabledChildrenCount: Int = 0,
    val nurseryChildrenCount: Int = 1,
    val motherUnder21: Boolean,
    val bothParentsWorking: Boolean,
    val isBorn2025OrLater: Boolean,
    val attendsNursery: Boolean,
    val isOutOfRegion: Boolean = false,
    val contractKind: SchoolContractKind,
    val monthlyGrossCents: Long,
)

data class MoneyEstimateResult(
    val auuMonthlyCents: Long,
    val auuAnnualCents: Long,
    val bonusNuoviNatiCents: Long,
    val bonusNidoAnnualCents: Long,
    val bonusMammeNote: String,
    val dailyPay100Cents: Long,
    val dailyPay80Cents: Long,
    val dailyPay30Cents: Long,
    val totalFirstYearBenefitsCents: Long,
    val extraDiscountsAndRights: List<String> = emptyList(),
)

data class ProcedureMilestone(
    val date: LocalDate,
    val title: String,
    val who: ParentRole,
    val detail: String,
)

fun buildProcedureTimeline(
    dueDate: LocalDate,
    formula: MaternityFormula,
    highRisk: Boolean,
): List<ProcedureMilestone> {
    val startOfPregnancy = dueDate.minusDays(280)
    val timeline = GenitoriCalculators.calculateTimeline(dueDate, formula)
    return buildList {
        add(
            ProcedureMilestone(
                date = startOfPregnancy.plusWeeks(8),
                title = "Certificato gravidanza + DVR Mansioni Protette",
                who = ParentRole.MOTHER,
                detail = "Richiedi certificato con DPP, esenzione M01-M50 e valutazione mansioni protette/ITL (Art. 7 D.Lgs. 151/01).",
            ),
        )
        if (highRisk) {
            add(
                ProcedureMilestone(
                    date = startOfPregnancy.plusWeeks(9),
                    title = "Interdizione anticipata ASL / ITL (100%)",
                    who = ParentRole.MOTHER,
                    detail = "Attiva subito l'interdizione: retribuzione al 100% senza intaccare i 5 mesi obbligatori.",
                ),
            )
        }
        add(
            ProcedureMilestone(
                date = startOfPregnancy.plusWeeks(20),
                title = "Ecografia Morfologica (19ª–21ª sett.)",
                who = ParentRole.BOTH,
                detail = "Controllo morfologico SSN gratuito in esenzione.",
            ),
        )
        if (formula != MaternityFormula.TWO_PLUS_THREE) {
            add(
                ProcedureMilestone(
                    date = timeline.flexibilityRequestBy,
                    title = "Scadenza domanda flessibilità (${formula.label})",
                    who = ParentRole.MOTHER,
                    detail = "Consegna certificato medico di idoneità prima dell'8° mese.",
                ),
            )
        }
        add(
            ProcedureMilestone(
                date = timeline.auuEligibleFrom,
                title = "Decorrenza Assegno Unico (7° mese)",
                who = ParentRole.BOTH,
                detail = "Matura il diritto all'Assegno Unico (arretrati liquidati alla nascita).",
            ),
        )
        add(
            ProcedureMilestone(
                date = timeline.maternityStart,
                title = "Inizio Maternità Obbligatoria (${formula.label})",
                who = ParentRole.MOTHER,
                detail = "5 mesi al 100% in nomina (80% INPS fuori nomina).",
            ),
        )
        add(
            ProcedureMilestone(
                date = timeline.paternityWindowStart,
                title = "Apertura finestra Paternità 10 gg (100%)",
                who = ParentRole.FATHER,
                detail = "Fruibile fino al ${timeline.paternityWindowEnd.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ITALIAN))} (preavviso 5 gg al DS).",
            ),
        )
        add(
            ProcedureMilestone(
                date = dueDate.plusDays(3),
                title = "Dichiarazione nascita, Codice Fiscale & Pediatra",
                who = ParentRole.BOTH,
                detail = "In ospedale entro 3 gg (10 gg in Comune) + scelta pediatra ASL + domanda AUU e Bonus Nuovi Nati 1.000€ su INPS.",
            ),
        )
        add(
            ProcedureMilestone(
                date = timeline.maternityEnd,
                title = "Fine Maternità -> Allattamento 2h/gg o Parentale",
                who = ParentRole.BOTH,
                detail = "Al rientro: 2h/gg allattamento fino a 1 anno del figlio (e tutela mansioni ridotte CS/AT/Docenti fino al ${dueDate.plusMonths(7).format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ITALIAN))}).",
            ),
        )
    }
}

data class CoupleLeaveSummary(
    val momParentalDays: Int,
    val dadParentalDays: Int,
    val totalParentalDays: Int,
    val coupleParentalMaxDays: Int,
    val dadBonusMonthUnlocked: Boolean,
    val used100Days: Int,
    val remaining100Days: Int,
    val used80Days: Int,
    val remaining80Days: Int,
    val used30Days: Int,
    val remaining30Days: Int,
    val usedPaternityDays: Int,
    val remainingPaternityDays: Int,
    val usedChildSick0To3Days: Int,
    val remainingChildSick0To3Days: Int,
    val aranWeekendWarnings: List<String>,
)

fun computeCoupleLeaves(
    entries: List<CoupleLeaveEntry>,
    extraParentalDaysFromAbsences: Int = 0,
    extraChildSickDaysFromAbsences: Int = 0,
    childUnderSix: Boolean = true,
    isTwins: Boolean = false,
): CoupleLeaveSummary {
    val parentalEntries = entries.filter { it.kind == CoupleLeaveKind.CONGEDO_PARENTALE }
    val momParental = parentalEntries.filter { it.parent == ParentRole.MOTHER }.sumOf { it.days }
    val dadParental = parentalEntries.filter { it.parent == ParentRole.FATHER }.sumOf { it.days }

    // Eventuali giorni di congedo parentale registrati in Assenze senza collegamento diretto a CoupleLeaveEntry
    val unlinkedExtraParental = extraParentalDaysFromAbsences.coerceAtLeast(0)
    val totalParental = momParental + dadParental + unlinkedExtraParental

    val dadBonusUnlocked = dadParental >= 90
    val coupleMax = if (dadBonusUnlocked) 330 else 300

    val used100 = minOf(totalParental, 30)
    val remaining100 = (30 - used100).coerceAtLeast(0)

    val after100 = (totalParental - used100).coerceAtLeast(0)
    val max80 = if (childUnderSix) 90 else 0
    val used80 = minOf(after100, max80)
    val remaining80 = (max80 - used80).coerceAtLeast(0)

    val after80 = (after100 - used80).coerceAtLeast(0)
    val max30Cap = (270 - used100 - used80).coerceAtLeast(0)
    val used30 = minOf(after80, max30Cap)
    val remaining30 = (max30Cap - used30).coerceAtLeast(0)

    val paternityCap = if (isTwins) 20 else 10
    val usedPaternity = entries.filter { it.kind == CoupleLeaveKind.PATERNITA_OBBLIGATORIA }.sumOf { it.days }
    val remainingPaternity = (paternityCap - usedPaternity).coerceAtLeast(0)

    val usedSick03 = entries.filter { it.kind == CoupleLeaveKind.MALATTIA_BAMBINO_0_3 }.sumOf { it.days } +
        extraChildSickDaysFromAbsences.coerceAtLeast(0)
    val remainingSick03 = (30 - usedSick03).coerceAtLeast(0)

    // Rilevamento automatico "Trappola ARAN Weekend": due periodi dello stesso genitore separati da 1-3 giorni (sab/dom)
    val warnings = buildList {
        listOf(ParentRole.MOTHER, ParentRole.FATHER).forEach { role ->
            val sorted = parentalEntries
                .filter { it.parent == role }
                .mapNotNull { entry ->
                    val start = runCatching { LocalDate.parse(entry.startDateIso) }.getOrNull()
                    val end = runCatching { LocalDate.parse(entry.endDateIso) }.getOrNull()
                    if (start != null && end != null) start to end else null
                }
                .sortedBy { it.first }
            for (i in 0 until sorted.size - 1) {
                val prevEnd = sorted[i].second
                val nextStart = sorted[i + 1].first
                val gapDays = java.time.temporal.ChronoUnit.DAYS.between(prevEnd, nextStart) - 1
                if (gapDays in 1..2) {
                    add("Attenzione ARAN (${role.label}): tra $prevEnd e $nextStart ci sono solo $gapDays giorni (sab/dom). Senza effettiva ripresa di servizio, vengono conteggiati nel congedo parentale!")
                }
            }
        }
    }

    return CoupleLeaveSummary(
        momParentalDays = momParental,
        dadParentalDays = dadParental,
        totalParentalDays = totalParental,
        coupleParentalMaxDays = coupleMax,
        dadBonusMonthUnlocked = dadBonusUnlocked,
        used100Days = used100,
        remaining100Days = remaining100,
        used80Days = used80,
        remaining80Days = remaining80,
        used30Days = used30,
        remaining30Days = remaining30,
        usedPaternityDays = usedPaternity,
        remainingPaternityDays = remainingPaternity,
        usedChildSick0To3Days = usedSick03,
        remainingChildSick0To3Days = remainingSick03,
        aranWeekendWarnings = warnings,
    )
}
