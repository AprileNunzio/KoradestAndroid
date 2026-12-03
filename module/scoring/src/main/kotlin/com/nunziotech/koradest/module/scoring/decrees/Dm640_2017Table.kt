package com.nunziotech.koradest.module.scoring.decrees

import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.RuleSource
import com.nunziotech.koradest.module.scoring.ServiceKind
import java.time.LocalDate

/**
 * Tabella di valutazione titoli ATA terza fascia per il triennio 2017/2021 (D.M. 640 del 30 agosto 2017).
 * Introduce il dimezzamento delle certificazioni informatiche (0,60 AA/AT, 0,30 CS e assimilati)
 * con ricalcolo obbligatorio anche sui titoli dichiarati nei trienni anteriori.
 */
object Dm640_2017Table {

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
        id = DecreeId.DM_640_2017,
        source = RuleSource(
            title = "Tabelle di valutazione dei titoli, allegati A/1-A/5, graduatorie ATA terza fascia 2017/2021",
            reference = "D.M. 640/2017",
            verifiedAgainstOfficialText = true,
            notes = listOf(
                "Certificazioni informatiche dimezzate rispetto al 2014: 0,60 punti per AA/AT e 0,30 punti per CS, CO, IF, GU, CR",
                "Ricalcolo applicato dalle segreterie anche alle certificazioni informatiche già inserite nel 2014",
                "Mese di servizio o frazione superiore a 15 giorni; mese calcolato su 30 giorni",
            ),
        ),
        effectiveFrom = LocalDate.of(2017, 8, 30),
        applicationDeadline = LocalDate.of(2017, 10, 30),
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
