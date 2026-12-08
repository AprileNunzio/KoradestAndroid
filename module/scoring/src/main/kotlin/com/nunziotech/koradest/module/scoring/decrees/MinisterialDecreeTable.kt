package com.nunziotech.koradest.module.scoring.decrees

import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.RuleSource
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ServiceKind
import java.time.LocalDate
import kotlinx.serialization.Serializable

/**
 * Identificatore univoco dei Decreti Ministeriali e Ordinanze che regolano le graduatorie ATA.
 * L'ordine dell'enum è cronologico per consentire confronti diretti di anteriorità normativa.
 */
@Serializable
enum class DecreeId(
    val shortReference: String,
    val trienniumLabel: String,
    val isThirdBand: Boolean,
) {
    DM_716_2014("D.M. 716/2014 (e prec. 2008-2014)", "2008/2017", isThirdBand = true),
    DM_640_2017("D.M. 640/2017", "2017/2021", isThirdBand = true),
    DM_50_2021("D.M. 50/2021", "2021/2024", isThirdBand = true),
    DM_89_2024("D.M. 89/2024", "2024/2027", isThirdBand = true),
    OM_21_2009_24M("O.M. 21/2009 (24 Mesi)", "Permanente", isThirdBand = false),
    ;

    companion object {
        val LatestThirdBand: DecreeId = DM_89_2024
        val ThirdBandOrdered: List<DecreeId> = entries.filter { it.isThirdBand }
    }
}

/**
 * Politica di transizione dei punteggi delle certificazioni informatiche rispetto ai trienni precedenti.
 */
enum class DigitalCertTransitionPolicy {
    /** Nessuna salvaguardia pregressa: vale la tabella corrente. */
    CURRENT_TABLE_ONLY,

    /** Ricalcolo obbligatorio al ribasso anche per titoli dichiarati nei trienni anteriori (es. D.M. 640/2017). */
    RECALCULATE_PRIOR_TO_CURRENT,

    /**
     * Clausola di salvaguardia (Nota L, Allegato A al D.M. 89/2024):
     * i candidati con certificazione informatica già valutata sul medesimo profilo fino al decreto
     * [safeguardCutoffDecree] incluso mantengono il punteggio acquisito secondo quel decreto.
     */
    SAFEGUARD_PRIOR_PROFILE_SCORE,
}

/**
 * Tariffe di valutazione del servizio per uno specifico profilo e tipologia, in millesimi di punto.
 */
data class DecreeServiceRate(
    val monthlyMilli: Int,
    val yearCapMilli: Int,
    val nonStateDivisor: Int = 2,
) {
    fun effectiveMonthlyMilli(sector: SchoolSector): Int =
        if (sector == SchoolSector.NON_STATE && nonStateDivisor > 1) monthlyMilli / nonStateDivisor else monthlyMilli
}

/**
 * Tabella dichiarativa completa per un singolo Decreto Ministeriale.
 * Separando ogni decreto in un file dedicato, i futuri aggiornamenti normativi (es. 2027/2030)
 * richiedono soltanto l'aggiunta di una nuova tabella senza toccare gli algoritmi di calcolo.
 */
data class MinisterialDecreeTable(
    val id: DecreeId,
    val source: RuleSource,
    val effectiveFrom: LocalDate,
    val applicationDeadline: LocalDate?,
    val supportedProfiles: Set<AtaProfile>,
    val ciadRequiredProfiles: Set<AtaProfile>,
    val ciadScoredProfiles: Map<AtaProfile, Int>,
    val culturePointsByProfile: Map<AtaProfile, Map<CultureItem, Int>>,
    val serviceRatesByProfile: Map<AtaProfile, Map<ServiceKind, DecreeServiceRate>>,
    val digitalPolicy: DigitalCertTransitionPolicy,
    val safeguardCutoffDecree: DecreeId? = null,
    val maxMonthsPerYear: Int = 12,
    val daysPerMonth: Int = 30,
    val fractionThresholdDays: Int = 15,
) {
    fun cultureMilli(profile: AtaProfile, item: CultureItem): Int? =
        culturePointsByProfile[profile]?.get(item)

    fun applicableCulture(profile: AtaProfile): List<CultureItem> =
        CultureItem.entries.filter { cultureMilli(profile, it) != null }

    fun serviceRate(profile: AtaProfile, kind: ServiceKind): DecreeServiceRate =
        serviceRatesByProfile[profile]?.get(kind) ?: DecreeServiceRate(monthlyMilli = 0, yearCapMilli = 0)

    fun requiresCiad(profile: AtaProfile): Boolean = profile in ciadRequiredProfiles

    fun ciadBonusMilli(profile: AtaProfile): Int = ciadScoredProfiles[profile] ?: 0
}
