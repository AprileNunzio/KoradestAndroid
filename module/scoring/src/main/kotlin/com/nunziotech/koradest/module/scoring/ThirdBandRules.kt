package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.module.scoring.decrees.DecreeId
import com.nunziotech.koradest.module.scoring.decrees.DecreeRegistry

internal data class ServiceRate(val monthlyMilli: Int, val yearCapMilli: Int)

/**
 * Facade retrocompatibile sulle tabelle dichiarative per Decreto Ministeriale ([DecreeRegistry]).
 * Tutti i punteggi e massimali risiedono esclusivamente nelle tabelle isolate per decreto.
 */
object ThirdBandRules {
    const val MaxMonthsPerYear = 12
    const val FractionThresholdDays = 15
    const val DaysPerMonth = 30

    val source: RuleSource
        get() = DecreeRegistry.latestThirdBand().source

    fun sourceFor(decreeId: DecreeId): RuleSource =
        DecreeRegistry.table(decreeId).source

    internal fun cultureMilli(
        profile: AtaProfile,
        item: CultureItem,
        decreeId: DecreeId = DecreeId.LatestThirdBand,
    ): Int? = DecreeRegistry.table(decreeId).cultureMilli(profile, item)

    fun applicableCulture(
        profile: AtaProfile,
        decreeId: DecreeId = DecreeId.LatestThirdBand,
    ): List<CultureItem> = DecreeRegistry.table(decreeId).applicableCulture(profile)

    internal fun serviceRate(
        profile: AtaProfile,
        kind: ServiceKind,
        decreeId: DecreeId = DecreeId.LatestThirdBand,
    ): ServiceRate {
        val rate = DecreeRegistry.table(decreeId).serviceRate(profile, kind)
        return ServiceRate(rate.monthlyMilli, rate.yearCapMilli)
    }

    internal fun effectiveMonthlyMilli(
        rate: ServiceRate,
        kind: ServiceKind,
        sector: SchoolSector,
    ): Int = if (sector == SchoolSector.NON_STATE && kind != ServiceKind.STATE_ADMINISTRATION) {
        rate.monthlyMilli / 2
    } else {
        rate.monthlyMilli
    }
}
