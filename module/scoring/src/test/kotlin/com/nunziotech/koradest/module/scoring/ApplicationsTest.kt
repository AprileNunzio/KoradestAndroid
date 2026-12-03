package com.nunziotech.koradest.module.scoring

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplicationsTest {

    @Test
    fun activeProfilesAdaptToDeclaredApplications() {
        val empty = ScoringProfile()
        assertFalse(CareerApplications.hasDeclaredProfiles(empty))
        assertEquals(AtaProfile.entries, CareerApplications.activeProfiles(empty))

        val app = CareerApplication(
            id = "app-1",
            rankingType = RankingType.THIRD_BAND_ATA,
            title = "Terza fascia ATA 2024/2027",
            periodLabel = "2024/2027",
            profiles = setOf(AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.TECHNICAL_ASSISTANT),
        )
        val profile = ScoringProfile(
            target = AtaProfile.SCHOOL_COLLABORATOR,
            applications = listOf(app),
        )
        assertTrue(CareerApplications.hasDeclaredProfiles(profile))
        assertEquals(
            listOf(AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.TECHNICAL_ASSISTANT),
            CareerApplications.activeProfiles(profile),
        )
        assertEquals(AtaProfile.ADMINISTRATIVE_ASSISTANT, CareerApplications.effectiveTarget(profile))
    }

    @Test
    fun resolvesAccessGradeFromApplicationDiplomaTitle() {
        val diploma = Title(
            id = "dip-1",
            kind = TitleKind.DIPLOMA,
            name = "Diploma Perito Informatico",
            obtainedOn = LocalDate.of(2018, 7, 10),
            grade = "90",
            gradeScale = 100,
        )
        val app = CareerApplication(
            id = "app-1",
            title = "Terza fascia 2024/2027",
            profiles = setOf(AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.TECHNICAL_ASSISTANT),
            accessTitleId = diploma.id,
        )
        val profile = ScoringProfile(
            target = AtaProfile.ADMINISTRATIVE_ASSISTANT,
            titles = listOf(diploma),
            applications = listOf(app),
        )
        val score = CareerEngine.score(
            AtaProfile.ADMINISTRATIVE_ASSISTANT,
            profile,
            LocalDate.of(2026, 10, 1),
            emptyList(),
        )
        assertEquals(9000, score.gradeMilli)
    }

    @Test
    fun parsesSlashGradeStringsWithoutExplicitScale() {
        val degree = Title(
            id = "deg-1",
            kind = TitleKind.DEGREE,
            name = "Laurea in Informatica",
            obtainedOn = LocalDate.of(2022, 7, 20),
            grade = "110/110",
            honors = true,
        )
        val fraction = degree.parsedGradeFraction()
        assertEquals(GradeFraction(11000, 11000), fraction)
    }

    @Test
    fun activeProfilesReflectOnlyLatestEnteredApplication() {
        val older = CareerApplication(
            id = "app-old",
            title = "Terza fascia 2021/2024",
            submittedOn = LocalDate.of(2021, 4, 15),
            profiles = setOf(
                AtaProfile.ADMINISTRATIVE_ASSISTANT,
                AtaProfile.TECHNICAL_ASSISTANT,
                AtaProfile.SCHOOL_COLLABORATOR,
            ),
        )
        val latest = CareerApplication(
            id = "app-new",
            title = "Terza fascia 2024/2027",
            submittedOn = LocalDate.of(2024, 6, 20),
            profiles = setOf(AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.TECHNICAL_ASSISTANT),
        )
        val profile = ScoringProfile(
            target = AtaProfile.SCHOOL_COLLABORATOR,
            applications = listOf(older, latest),
        )
        assertEquals(latest.id, CareerApplications.latestApplication(profile)?.id)
        assertEquals(
            listOf(AtaProfile.ADMINISTRATIVE_ASSISTANT, AtaProfile.TECHNICAL_ASSISTANT),
            CareerApplications.activeProfiles(profile),
        )
        assertEquals(AtaProfile.ADMINISTRATIVE_ASSISTANT, CareerApplications.effectiveTarget(profile))
    }
}
