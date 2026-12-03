package com.nunziotech.koradest.module.scoring.decrees

import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.RuleSource
import com.nunziotech.koradest.module.scoring.ServiceKind
import java.time.LocalDate

/**
 * Tabella di valutazione per le Graduatorie Permanenti (I fascia ATA — 24 mesi, O.M. 23 febbraio 2009 n. 21).
 */
object Om21_2009PermanentTable {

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
        id = DecreeId.OM_21_2009_24M,
        source = RuleSource(
            title = "Tabelle di valutazione titoli Graduatorie Permanenti ATA (24 mesi — I fascia)",
            reference = "O.M. 21/2009, allegati A/1-A/5",
            verifiedAgainstOfficialText = true,
            notes = listOf(
                "Requisito di accesso: almeno 23 mesi e 16 giorni (706 giorni commerciali) di servizio statale nel profilo o immediatamente superiore",
                "Servizio senza tetto annuale dei 6 punti; mese commerciale di 30 giorni o frazione superiore a 15 giorni",
                "Per AA: dattilografia/informatica valutata 1,00 punto (un solo titolo)",
            ),
        ),
        effectiveFrom = LocalDate.of(2009, 2, 23),
        applicationDeadline = null,
        supportedProfiles = AtaProfile.entries.filterNot { it == AtaProfile.SCHOOL_OPERATOR }.toSet(),
        ciadRequiredProfiles = emptySet(),
        ciadScoredProfiles = emptyMap(),
        culturePointsByProfile = mapOf(
            AtaProfile.ADMINISTRATIVE_ASSISTANT to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.PROFESSIONAL_QUALIFICATION_OFFICE to 1500,
                CultureItem.TYPING_CERTIFICATE to 1000,
                CultureItem.DIGITAL_CERTIFICATION to 1000,
                CultureItem.CONTEST_ELIGIBILITY to 1000,
            ),
            AtaProfile.TECHNICAL_ASSISTANT to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
            ),
            AtaProfile.COOK to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
            ),
            AtaProfile.NURSE to mapOf(
                CultureItem.DEGREE to 2000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
            ),
            AtaProfile.WARDROBE_KEEPER to mapOf(
                CultureItem.DIPLOMA to 3000,
                CultureItem.CONTEST_ELIGIBILITY to 2000,
            ),
            AtaProfile.FARM_OPERATOR to mapOf(
                CultureItem.DIPLOMA to 3000,
            ),
            AtaProfile.SCHOOL_COLLABORATOR to emptyMap(),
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
