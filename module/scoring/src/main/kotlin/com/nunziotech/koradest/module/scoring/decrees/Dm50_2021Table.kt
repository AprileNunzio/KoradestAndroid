package com.nunziotech.koradest.module.scoring.decrees

import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.RuleSource
import com.nunziotech.koradest.module.scoring.ServiceKind
import java.time.LocalDate

/**
 * Tabella di valutazione titoli ATA terza fascia per il triennio 2021/2024 (D.M. 50 del 3 marzo 2021).
 * Conferma i punteggi delle certificazioni informatiche a 0,60 punti per AA/AT e 0,30 punti per CS e assimilati.
 */
object Dm50_2021Table {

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
        id = DecreeId.DM_50_2021,
        source = RuleSource(
            title = "Tabelle di valutazione dei titoli, allegati A/1-A/5, graduatorie ATA terza fascia 2021/2024",
            reference = "D.M. 50/2021",
            verifiedAgainstOfficialText = true,
            notes = listOf(
                "Certificazioni informatiche confermate a 0,60 punti per AA/AT e 0,30 punti per CS, CO, IF, GU, CR",
                "Chi ha dichiarato una certificazione informatica entro il D.M. 50/2021 conserva questo punteggio nel D.M. 89/2024 sullo stesso profilo",
                "Mese di servizio o frazione superiore a 15 giorni; mese calcolato su 30 giorni",
            ),
        ),
        effectiveFrom = LocalDate.of(2021, 3, 3),
        applicationDeadline = LocalDate.of(2021, 4, 22),
        supportedProfiles = AtaProfile.entries.filterNot { it == AtaProfile.SCHOOL_OPERATOR }.toSet(),
        ciadRequiredProfiles = emptySet(),
        ciadScoredProfiles = emptyMap(),
        culturePointsByProfile = mapOf(
            AtaProfile.ADMINISTRATIVE_ASSISTANT to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE to 1500,
                CultureItem.TYPING_CERTIFICATE to 1000,
                CultureItem.CONTEST_ELIGIBILITY to 1000,
                CultureItem.DIGITAL_CERTIFICATION to 600,
            ),
            AtaProfile.TECHNICAL_ASSISTANT to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 600,
            ),
            AtaProfile.COOK to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 300,
            ),
            AtaProfile.NURSE to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 300,
            ),
            AtaProfile.WARDROBE_KEEPER to mapOf(
                CultureItem.DIPLOMA to 3000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 300,
            ),
            AtaProfile.FARM_OPERATOR to mapOf(
                CultureItem.DIPLOMA to 3000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 300,
            ),
            AtaProfile.SCHOOL_COLLABORATOR to mapOf(
                CultureItem.DIGITAL_CERTIFICATION to 300,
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
        ),
        digitalPolicy = DigitalCertTransitionPolicy.RECALCULATE_PRIOR_TO_CURRENT,
    )
}
