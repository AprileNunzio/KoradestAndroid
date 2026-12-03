package com.nunziotech.koradest.module.scoring.decrees

import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.RuleSource
import com.nunziotech.koradest.module.scoring.ServiceKind
import java.time.LocalDate

/**
 * Tabella storica pre-2017 (D.M. 59/2008, D.M. 104/2011, D.M. 716/2014).
 * Le certificazioni informatiche (EIPASS, ECDL Specialised, PEKIT, EUCIP, IC3, CISCO)
 * erano valutate 1,20 punti per AA/AT e 0,60 punti per CS e profili assimilati.
 */
object Dm716_2014Table {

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
        id = DecreeId.DM_716_2014,
        source = RuleSource(
            title = "Tabelle storiche di valutazione titoli ATA terza fascia (D.M. 59/2008 – D.M. 716/2014)",
            reference = "D.M. 716/2014",
            verifiedAgainstOfficialText = true,
            notes = listOf(
                "Certificazioni informatiche (EIPASS, ECDL Spec., PEKIT, IC3, CISCO): 1,20 punti per AA/AT e 0,60 punti per CS e profili assimilati",
                "I punteggi delle certificazioni informatiche del 2014 sono stati successivamente dimezzati dal D.M. 640/2017",
                "Mese di servizio o frazione superiore a 15 giorni; mese calcolato su 30 giorni",
                "Profilo Operatore Scolastico (A/6) non ancora istituito in questo triennio",
            ),
        ),
        effectiveFrom = LocalDate.of(2008, 6, 26),
        applicationDeadline = LocalDate.of(2014, 10, 8),
        supportedProfiles = AtaProfile.entries.filterNot { it == AtaProfile.SCHOOL_OPERATOR }.toSet(),
        ciadRequiredProfiles = emptySet(),
        ciadScoredProfiles = emptyMap(),
        culturePointsByProfile = mapOf(
            AtaProfile.ADMINISTRATIVE_ASSISTANT to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE to 1500,
                CultureItem.TYPING_CERTIFICATE to 1000,
                CultureItem.CONTEST_ELIGIBILITY to 1000,
                CultureItem.DIGITAL_CERTIFICATION to 1200,
            ),
            AtaProfile.TECHNICAL_ASSISTANT to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 1200,
            ),
            AtaProfile.COOK to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 600,
            ),
            AtaProfile.NURSE to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 600,
            ),
            AtaProfile.WARDROBE_KEEPER to mapOf(
                CultureItem.DIPLOMA to 3000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 600,
            ),
            AtaProfile.FARM_OPERATOR to mapOf(
                CultureItem.DIPLOMA to 3000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
                CultureItem.DIGITAL_CERTIFICATION to 600,
            ),
            AtaProfile.SCHOOL_COLLABORATOR to mapOf(
                CultureItem.DIGITAL_CERTIFICATION to 600,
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
        digitalPolicy = DigitalCertTransitionPolicy.CURRENT_TABLE_ONLY,
    )
}
