package com.nunziotech.koradest.module.scoring

internal data class ServiceRate(val monthlyMilli: Int, val yearCapMilli: Int)

object ThirdBandRules {
    const val MaxMonthsPerYear = 12
    const val FractionThresholdDays = 15
    const val DaysPerMonth = 30

    val source = RuleSource(
        title = "Tabelle di valutazione dei titoli, allegati A/1-A/6, graduatorie di circolo e di istituto ATA terza fascia",
        reference = "DM 89/2024",
        verifiedAgainstOfficialText = true,
        notes = listOf(
            "Mese di servizio o frazione superiore a 15 giorni; mese calcolato su 30 giorni",
            "Servizi coincidenti: il periodo vale una sola volta, con il servizio piu favorevole",
            "Tempo parziale: punteggio assegnato per intero",
            "Arrotondamento al centesimo con terza cifra decimale uguale o maggiore di 5 verso l'alto",
            "Verificare sempre il risultato con il bando e la segreteria della scuola",
        ),
    )

    internal fun cultureMilli(profile: AtaProfile, item: CultureItem): Int? = when (profile.annex) {
        "A/1" -> when (item) {
            CultureItem.DEGREE -> 2000
            CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE -> 1500
            CultureItem.TYPING_CERTIFICATE -> 1000
            CultureItem.CONTEST_ELIGIBILITY -> 1000
            CultureItem.DIGITAL_CERTIFICATION -> 250
            else -> null
        }
        "A/2" -> when (item) {
            CultureItem.DEGREE -> 2000
            CultureItem.CONTEST_ELIGIBILITY -> 2000
            CultureItem.DIGITAL_CERTIFICATION -> 250
            else -> null
        }
        "A/3", "A/4" -> when (item) {
            CultureItem.DIPLOMA -> 3000
            CultureItem.CONTEST_ELIGIBILITY -> 2000
            CultureItem.DIGITAL_CERTIFICATION -> 250
            else -> null
        }
        else -> when (item) {
            CultureItem.SOCIAL_CARE_QUALIFICATION -> 1000
            CultureItem.DIGITAL_CERTIFICATION -> 250
            else -> null
        }
    }

    fun applicableCulture(profile: AtaProfile): List<CultureItem> =
        CultureItem.entries.filter { cultureMilli(profile, it) != null }

    internal fun serviceRate(profile: AtaProfile, kind: ServiceKind): ServiceRate = when (kind) {
        ServiceKind.PROFILE_SPECIFIC -> ServiceRate(500, 6000)
        ServiceKind.STATE_ADMINISTRATION -> ServiceRate(50, 600)
        ServiceKind.OTHER_SCHOOL -> when (profile.annex) {
            "A/1", "A/2" -> ServiceRate(100, 1200)
            else -> ServiceRate(150, 1800)
        }
    }

    internal fun effectiveMonthlyMilli(rate: ServiceRate, kind: ServiceKind, sector: SchoolSector): Int =
        if (sector == SchoolSector.NON_STATE && kind != ServiceKind.STATE_ADMINISTRATION) rate.monthlyMilli / 2 else rate.monthlyMilli
}
