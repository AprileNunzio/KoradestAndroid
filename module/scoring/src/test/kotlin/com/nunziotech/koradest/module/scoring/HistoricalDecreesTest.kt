package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.module.scoring.decrees.DecreeId
import com.nunziotech.koradest.module.scoring.decrees.DecreeRegistry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoricalDecreesTest {

    private val eipass2008 = Title(
        id = "eipass-2008",
        kind = TitleKind.DIGITAL_CERTIFICATION,
        name = "EIPASS 7 Moduli",
        obtainedOn = LocalDate.of(2008, 5, 10),
    )

    @Test
    fun historicalPre2017DecreeScoresEipassAt120ForAaAtAnd060ForCs() {
        val profile = ScoringProfile(titles = listOf(eipass2008))

        val aa = ThirdBandEngine.evaluate(AtaProfile.ADMINISTRATIVE_ASSISTANT, profile, DecreeId.DM_716_2014)
        val at = ThirdBandEngine.evaluate(AtaProfile.TECHNICAL_ASSISTANT, profile, DecreeId.DM_716_2014)
        val cs = ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, profile, DecreeId.DM_716_2014)

        assertEquals(1200, aa.culture.single().milli)
        assertEquals(1200, at.culture.single().milli)
        assertEquals(600, cs.culture.single().milli)
    }

    @Test
    fun dm640AndDm50HalveHistoricalDigitalCertificationTo060And030() {
        val profile = ScoringProfile(
            titles = listOf(eipass2008),
            applications = listOf(
                CareerApplication(
                    id = "app-2014",
                    title = "Terza Fascia 2014/2017",
                    periodLabel = "2014/2017",
                    submittedOn = LocalDate.of(2014, 10, 1),
                    profiles = setOf(AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.SCHOOL_COLLABORATOR),
                    attachedTitleIds = setOf(eipass2008.id),
                ),
            ),
        )

        val aa2017 = ThirdBandEngine.evaluate(AtaProfile.ADMINISTRATIVE_ASSISTANT, profile, DecreeId.DM_640_2017)
        val cs2021 = ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, profile, DecreeId.DM_50_2021)

        assertEquals(600, aa2017.culture.single().milli)
        assertNull(aa2017.culture.single().safeguardedFrom)
        assertEquals(300, cs2021.culture.single().milli)
    }

    @Test
    fun dm89SafeguardsPriorProfileScoreAndApplies025ToNewProfiles() {
        val profile = ScoringProfile(
            titles = listOf(eipass2008),
            applications = listOf(
                CareerApplication(
                    id = "app-2021",
                    title = "Terza Fascia 2021/2024",
                    periodLabel = "2021/2024",
                    submittedOn = LocalDate.of(2021, 4, 15),
                    profiles = setOf(AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.SCHOOL_COLLABORATOR),
                    attachedTitleIds = setOf(eipass2008.id),
                ),
                CareerApplication(
                    id = "app-2024",
                    title = "Terza Fascia 2024/2027",
                    periodLabel = "2024/2027",
                    submittedOn = LocalDate.of(2024, 6, 10),
                    profiles = setOf(
                        AtaProfile.ADMINISTRATIVE_ASSISTANT,
                        AtaProfile.TECHNICAL_ASSISTANT,
                        AtaProfile.SCHOOL_COLLABORATOR,
                    ),
                    attachedTitleIds = setOf(eipass2008.id),
                ),
            ),
        )

        val aa = CareerEngine.score(AtaProfile.ADMINISTRATIVE_ASSISTANT, profile, LocalDate.of(2026, 1, 1), emptyList())
        val at = CareerEngine.score(AtaProfile.TECHNICAL_ASSISTANT, profile, LocalDate.of(2026, 1, 1), emptyList())
        val cs = CareerEngine.score(AtaProfile.SCHOOL_COLLABORATOR, profile, LocalDate.of(2026, 1, 1), emptyList())

        assertEquals(DecreeId.DM_89_2024, aa.decreeId)
        assertEquals(600, aa.culture.single().milli)
        assertEquals(DecreeId.DM_50_2021, aa.culture.single().safeguardedFrom)

        assertEquals(250, at.culture.single().milli)
        assertNull(at.culture.single().safeguardedFrom)

        assertEquals(300, cs.culture.single().milli)
        assertEquals(DecreeId.DM_50_2021, cs.culture.single().safeguardedFrom)
    }

    @Test
    fun explicitFirstDeclaredDecreeOnTitleEnablesSafeguardWithoutOldApplications() {
        val eipassDeclaredIn2014 = eipass2008.copy(
            firstDeclaredDecreeByProfile = mapOf(
                AtaProfile.ADMINISTRATIVE_ASSISTANT to DecreeId.DM_716_2014,
            ),
        )
        val profile = ScoringProfile(titles = listOf(eipassDeclaredIn2014))

        val aa = ThirdBandEngine.evaluate(AtaProfile.ADMINISTRATIVE_ASSISTANT, profile, DecreeId.DM_89_2024)
        val at = ThirdBandEngine.evaluate(AtaProfile.TECHNICAL_ASSISTANT, profile, DecreeId.DM_89_2024)

        assertEquals(600, aa.culture.single().milli)
        assertEquals(DecreeId.DM_50_2021, aa.culture.single().safeguardedFrom)
        assertEquals(250, at.culture.single().milli)
        assertNull(at.culture.single().safeguardedFrom)
    }

    @Test
    fun ciadScores025ForCsOnlyInDm89AndDoesNotDowngradeSafeguardedDigitalCert() {
        val ciad = Title(
            id = "ciad-2024",
            kind = TitleKind.DIGITAL_LITERACY,
            name = "EIPASS 7 Moduli Standard (CIAD)",
            obtainedOn = LocalDate.of(2024, 6, 1),
        )
        val onlyCiad = ScoringProfile(titles = listOf(ciad))
        val csCiad = ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, onlyCiad, DecreeId.DM_89_2024)
        val aaCiad = ThirdBandEngine.evaluate(AtaProfile.ADMINISTRATIVE_ASSISTANT, onlyCiad, DecreeId.DM_89_2024)

        assertEquals(250, csCiad.culture.single().milli)
        assertEquals(0, aaCiad.culture.size)

        val safeguardedAndCiad = ScoringProfile(
            titles = listOf(
                ciad,
                eipass2008.copy(firstDeclaredDecreeByProfile = mapOf(AtaProfile.SCHOOL_COLLABORATOR to DecreeId.DM_50_2021)),
            ),
        )
        val csBoth = ThirdBandEngine.evaluate(AtaProfile.SCHOOL_COLLABORATOR, safeguardedAndCiad, DecreeId.DM_89_2024)
        assertEquals(1, csBoth.culture.size)
        assertEquals(300, csBoth.culture.single().milli)
    }

    @Test
    fun infersDecreeIdFromApplicationPeriodAndYear() {
        assertEquals(
            DecreeId.DM_716_2014,
            DecreeRegistry.resolveForApplication(CareerApplication(id = "1", title = "2008", periodLabel = "2008/2011")),
        )
        assertEquals(
            DecreeId.DM_640_2017,
            DecreeRegistry.resolveForApplication(CareerApplication(id = "2", title = "2017", periodLabel = "2017/2021")),
        )
        assertEquals(
            DecreeId.DM_50_2021,
            DecreeRegistry.resolveForApplication(CareerApplication(id = "3", title = "2021", periodLabel = "2021/2024")),
        )
        assertEquals(
            DecreeId.DM_89_2024,
            DecreeRegistry.resolveForApplication(CareerApplication(id = "4", title = "2024", periodLabel = "2024/2027")),
        )
    }
}
