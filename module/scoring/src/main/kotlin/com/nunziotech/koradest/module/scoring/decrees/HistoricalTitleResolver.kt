package com.nunziotech.koradest.module.scoring.decrees

import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.CultureLine
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.Title
import com.nunziotech.koradest.module.scoring.TitleKind
import java.time.LocalDate

/**
 * Motore di storicizzazione dei titoli culturali e delle certificazioni informatiche.
 *
 * Determina il punteggio esatto di ogni [CultureItem] per un dato [AtaProfile] e [DecreeId],
 * incrociando:
 * 1. Eventuali override convalidati dalla scuola capofila ([Title.validatedScoreOverrideMilli]);
 * 2. Il primo decreto in cui il titolo è stato inserito su quello specifico profilo — ricavato sia
 *    dalle domande storiche ([ScoringProfile.applications]) sia dal campo esplicito del titolo
 *    ([Title.firstDeclaredDecreeByProfile]);
 * 3. La politica di transizione del decreto vigente:
 *    - D.M. 640/2017 e D.M. 50/2021: ricalcolo obbligatorio al ribasso (es. 1,20 → 0,60; 0,60 → 0,30);
 *    - D.M. 89/2024 (Nota L Allegato A): clausola di salvaguardia — chi aveva già dichiarato
 *      la certificazione sul medesimo profilo entro il D.M. 50/2021 conserva 0,60 (AA/AT) o 0,30 (CS),
 *      mentre i nuovi inserimenti o nuovi profili 2024 prendono 0,25.
 */
object HistoricalTitleResolver {

    fun resolveCultureLines(
        profile: AtaProfile,
        input: ScoringProfile,
        decreeId: DecreeId,
        asOf: LocalDate = LocalDate.MAX,
    ): List<CultureLine> {
        val table = DecreeRegistry.table(decreeId)
        val eligibleTitles = input.titles.filter { !it.obtainedOn.isAfter(asOf) }
        val presentItems = input.culture + eligibleTitles.mapNotNull { it.kind.culture }

        val lines = mutableListOf<CultureLine>()

        for (item in table.applicableCulture(profile)) {
            if (item !in presentItems) continue
            val resolved = resolveItem(
                profile = profile,
                item = item,
                table = table,
                eligibleTitles = eligibleTitles,
                input = input,
            )
            if (resolved != null) lines += resolved
        }

        // Nel D.M. 89/2024 la CIAD (DIGITAL_LITERACY) vale 0,25 pt per CS se non già conteggiata
        // una certificazione informatica con punteggio superiore (max 1 certificazione digitale).
        val ciadBonus = table.ciadBonusMilli(profile)
        val hasCiad = eligibleTitles.any { it.kind == TitleKind.DIGITAL_LITERACY }
        if (ciadBonus > 0 && hasCiad) {
            val existingDigital = lines.firstOrNull { it.item == CultureItem.DIGITAL_CERTIFICATION }
            if (existingDigital == null) {
                lines += CultureLine(
                    item = CultureItem.DIGITAL_CERTIFICATION,
                    milli = ciadBonus,
                    decreeId = decreeId,
                )
            }
        }

        return lines
    }

    /**
     * Risolve il punteggio di un singolo [CultureItem] scegliendo il titolo più favorevole
     * posseduto dall'utente nella categoria (poiché in III fascia si valuta un solo titolo per voce).
     */
    private fun resolveItem(
        profile: AtaProfile,
        item: CultureItem,
        table: MinisterialDecreeTable,
        eligibleTitles: List<Title>,
        input: ScoringProfile,
    ): CultureLine? {
        val baseMilli = table.cultureMilli(profile, item) ?: return null
        val matchingTitles = eligibleTitles.filter { it.kind.culture == item }

        // Se esiste un punteggio convalidato manualmente dalla scuola capofila, ha priorità massima.
        val overrideMilli = matchingTitles
            .mapNotNull { it.validatedScoreOverrideMilli[profile] }
            .maxOrNull()
        if (overrideMilli != null) {
            return CultureLine(
                item = item,
                milli = overrideMilli,
                decreeId = table.id,
            )
        }

        if (item == CultureItem.DIGITAL_CERTIFICATION &&
            table.digitalPolicy == DigitalCertTransitionPolicy.SAFEGUARD_PRIOR_PROFILE_SCORE
        ) {
            val cutoff = table.safeguardCutoffDecree ?: DecreeId.DM_50_2021
            val cutoffTable = DecreeRegistry.table(cutoff)
            val safeguardMilli = cutoffTable.cultureMilli(profile, item)
            val earliestPrior = matchingTitles
                .mapNotNull { earliestDeclaredDecree(it, profile, input) }
                .filter { it.isThirdBand && it.ordinal <= cutoff.ordinal }
                .minByOrNull { it.ordinal }

            if (earliestPrior != null && safeguardMilli != null && safeguardMilli > baseMilli) {
                return CultureLine(
                    item = item,
                    milli = safeguardMilli,
                    decreeId = table.id,
                    safeguardedFrom = cutoff,
                )
            }
        }

        return CultureLine(
            item = item,
            milli = baseMilli,
            decreeId = table.id,
        )
    }

    /**
     * Individua il decreto più antico in cui [title] è stato dichiarato per lo specifico [profile],
     * combinando il campo esplicito del titolo con lo storico delle domande inserite.
     */
    fun earliestDeclaredDecree(
        title: Title,
        profile: AtaProfile,
        input: ScoringProfile,
    ): DecreeId? {
        val candidates = buildList {
            title.firstDeclaredDecreeByProfile[profile]?.let(::add)
            input.applications
                .filter { app ->
                    profile in app.profiles &&
                        (title.id in app.attachedTitleIds || title.id == app.accessTitleId)
                }
                .map { DecreeRegistry.resolveForApplication(it) }
                .filter { it.isThirdBand }
                .forEach(::add)
        }
        return candidates.minByOrNull { it.ordinal }
    }
}
