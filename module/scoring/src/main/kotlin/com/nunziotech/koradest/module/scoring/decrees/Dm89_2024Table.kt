package com.nunziotech.koradest.module.scoring.decrees

import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.RuleSource
import com.nunziotech.koradest.module.scoring.ServiceKind
import java.time.LocalDate

/**
 * Tabella di valutazione titoli ATA terza fascia per il triennio 2024/2027 (D.M. 89 del 21 maggio 2024).
 * - Introduce il profilo Operatore Scolastico (A/6) e il requisito CIAD (obbligatorio per tutti i profili tranne CS).
 * - Uniforma le nuove certificazioni informatiche a 0,25 punti su tutti i profili.
 * - Applica la clausola di salvaguardia (Nota L, Allegato A): i titoli informatici già valutati sullo stesso
 *   profilo fino al D.M. 50/2021 incluso conservano il punteggio acquisito (0,60 AA/AT; 0,30 CS e assimilati).
 */
object Dm89_2024Table {

    private val fullService = DecreeServiceRate(monthlyMilli = 500, yearCapMilli = 6000)
    private val stateAdminService = DecreeServiceRate(monthlyMilli = 50, yearCapMilli = 600, nonStateDivisor = 1)
    private val otherSchoolHigh = DecreeServiceRate(monthlyMilli = 100, yearCapMilli = 1200)
    private val otherSchoolBase = DecreeServiceRate(monthlyMilli = 150, yearCapMilli = 1800)

    private fun rates(otherSchool: DecreeServiceRate): Map<ServiceKind, DecreeServiceRate> = mapOf(
        ServiceKind.PROFILE_SPECIFIC to fullService,
        ServiceKind.OTHER_SCHOOL to otherSchool,
        ServiceKind.STATE_ADMINISTRATION to stateAdminService,
    )

    val table: MinisterialDecreeTable = MinisterialDecreeTable(
        id = DecreeId.DM_89_2024,
        source = RuleSource(
            title = "Tabelle di valutazione dei titoli, allegati A/1-A/6, graduatorie di circolo e di istituto ATA terza fascia",
            reference = "D.M. 89/2024",
            verifiedAgainstOfficialText = true,
            notes = listOf(
                "Mese di servizio o frazione superiore a 15 giorni; mese calcolato su 30 giorni",
                "Servizi coincidenti: il periodo vale una sola volta, con il servizio più favorevole",
                "Tempo parziale: punteggio assegnato per intero",
                "Certificazioni informatiche: 0,25 pt per i nuovi inserimenti; clausola di salvaguardia (Nota L) per titoli già valutati sul medesimo profilo entro il D.M. 50/2021 (0,60 AA/AT, 0,30 CS)",
                "CIAD obbligatoria come titolo di accesso per tutti i profili tranne CS (per CS vale 0,25 pt)",
                "Arrotondamento al centesimo con terza cifra decimale uguale o maggiore di 5 verso l'alto",
            ),
        ),
        effectiveFrom = LocalDate.of(2024, 5, 21),
        applicationDeadline = LocalDate.of(2024, 6, 28),
        supportedProfiles = AtaProfile.entries.toSet(),
        ciadRequiredProfiles = AtaProfile.entries.filterNot { it == AtaProfile.SCHOOL_COLLABORATOR }.toSet(),
        ciadScoredProfiles = mapOf(AtaProfile.SCHOOL_COLLABORATOR to 250),
        culturePointsByProfile = mapOf(
            AtaProfile.ADMINISTRATIVE_ASSISTANT to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE to 1500,
                CultureItem.TYPING_CERTIFICATE to 1000,
                CultureItem.CONTEST_ELIGIBILITY to 1000,
                CultureItem.DIGITAL_CERTIFICATION to 250,
            ),
            AtaProfile.TECHNICAL_ASSISTANT to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 250,
            ),
            AtaProfile.COOK to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 250,
            ),
            AtaProfile.NURSE to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 250,
            ),
            AtaProfile.WARDROBE_KEEPER to mapOf(
                CultureItem.DIPLOMA to 3000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 250,
            ),
            AtaProfile.FARM_OPERATOR to mapOf(
                CultureItem.DIPLOMA to 3000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 250,
            ),
            AtaProfile.SCHOOL_COLLABORATOR to mapOf(
                CultureItem.SOCIAL_CARE_QUALIFICATION to 1000,
                CultureItem.DIGITAL_CERTIFICATION to 250,
            ),
            AtaProfile.SCHOOL_OPERATOR to mapOf(
                CultureItem.SOCIAL_CARE_QUALIFICATION to 1000,
                CultureItem.DIGITAL_CERTIFICATION to 250,
            ),
        ),
        serviceRatesByProfile = mapOf(
            AtaProfile.ADMINISTRATIVE_ASSISTANT to rates(otherSchoolHigh),
            AtaProfile.TECHNICAL_ASSISTANT to rates(otherSchoolHigh),
            AtaProfile.COOK to rates(otherSchoolHigh),
            AtaProfile.NURSE to rates(otherSchoolHigh),
            AtaProfile.WARDROBE_KEEPER to rates(otherSchoolBase),
            AtaProfile.FARM_OPERATOR to rates(otherSchoolBase),
            AtaProfile.SCHOOL_COLLABORATOR to rates(otherSchoolBase),
            AtaProfile.SCHOOL_OPERATOR to rates(otherSchoolBase),
        ),
        digitalPolicy = DigitalCertTransitionPolicy.SAFEGUARD_PRIOR_PROFILE_SCORE,
        safeguardCutoffDecree = DecreeId.DM_50_2021,
    )
}
