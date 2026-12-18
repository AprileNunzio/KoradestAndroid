package com.nunziotech.koradest.module.scoring.decrees

import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.CultureLine
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.Title
import com.nunziotech.koradest.module.scoring.TitleKind
import java.time.LocalDate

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

    private fun resolveItem(
        profile: AtaProfile,
        item: CultureItem,
        table: MinisterialDecreeTable,
        eligibleTitles: List<Title>,
        input: ScoringProfile,
    ): CultureLine? {
        val baseMilli = table.cultureMilli(profile, item) ?: return null
        val matchingTitles = eligibleTitles.filter { it.kind.culture == item }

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
