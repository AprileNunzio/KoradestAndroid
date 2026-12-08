package com.nunziotech.koradest.feature.home

import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaField
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaRecordKind
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import com.nunziotech.koradest.feature.home.autofill.AutoFill
import com.nunziotech.koradest.feature.home.autofill.AutoFillSources
import com.nunziotech.koradest.feature.home.autofill.Proposal
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.PersonalProfile
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.ScoringProfile
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoFillTest {

    private val today = LocalDate.of(2026, 11, 29)
    private val noipa = NoipaSnapshot(
        NoipaProfile("MARIO DE LUCA", "", "", "", "1234"), emptyList(), emptyList(), emptyList(),
    )
    private val archive = NoipaArchive(
        records = listOf(
            NoipaRecord(
                NoipaRecordKind.RESIDENCE,
                "",
                listOf(
                    NoipaField(NoipaFieldKey.ADDRESS, "VIA ROMA 1"),
                    NoipaField(NoipaFieldKey.CITY, "NAPOLI"),
                    NoipaField(NoipaFieldKey.PROVINCE, "NAPOLI"),
                    NoipaField(NoipaFieldKey.POSTCODE, "80100"),
                ),
            ),
        ),
    )

    private fun proposals(profile: PersonalProfile) = AutoFill.proposals(
        AutoFillSources(noipa, archive, profile, ScoringProfile(), FamilyPlan()), { null }, { "NA" }, today,
    )

    @Test
    fun proposesOnlyWhatIsStillEmpty() {
        val all = proposals(PersonalProfile())
        val name = all.filterIsInstance<Proposal.Name>().single()
        assertEquals("Mario", name.identity.firstName)
        assertEquals("De Luca", name.identity.lastName)
        val residence = all.filterIsInstance<Proposal.Residence>().single()
        assertEquals("NA", residence.address.province)
        assertEquals("1234", all.filterIsInstance<Proposal.SalaryAccount>().single().account.lastFour)
        val filled = proposals(PersonalProfile(identity = Identity("Anna", "Verdi")))
        assertTrue(filled.none { it is Proposal.Name })
    }

    @Test
    fun classifiesEachImportedSchoolContractByItsOwnProfile() {
        val multiArchive = NoipaArchive(
            records = listOf(
                NoipaRecord(
                    NoipaRecordKind.EMPLOYMENT,
                    "",
                    listOf(
                        NoipaField(NoipaFieldKey.START_DATE, "01/09/2023"),
                        NoipaField(NoipaFieldKey.END_DATE, "30/06/2024"),
                        NoipaField(NoipaFieldKey.QUALIFICATION, "COLLABORATORE SCOLASTICO"),
                    ),
                ),
                NoipaRecord(
                    NoipaRecordKind.EMPLOYMENT,
                    "",
                    listOf(
                        NoipaField(NoipaFieldKey.START_DATE, "01/09/2024"),
                        NoipaField(NoipaFieldKey.END_DATE, "31/08/2025"),
                        NoipaField(NoipaFieldKey.QUALIFICATION, "ASS.TE AMM.VO"),
                    ),
                ),
            ),
            school = listOf(
                SchoolPayrollRow(
                    SchoolPayrollSection.CONTRACTS,
                    listOf(
                        "MARIO DE LUCA", "", "Supplenza fino al 30 giugno", "Z0000001",
                        "01/09/2023", "30/06/2024", "Acquisito", "NAIC000001", "36:00",
                    ),
                    emptyList(),
                    2024,
                ),
                SchoolPayrollRow(
                    SchoolPayrollSection.CONTRACTS,
                    listOf(
                        "MARIO DE LUCA", "", "Supplenza annuale", "Z0000002",
                        "01/09/2024", "31/08/2025", "Acquisito", "NAIC000002", "36:00",
                    ),
                    emptyList(),
                    2025,
                ),
            ),
        )
        val services = AutoFill.proposals(
            AutoFillSources(noipa, multiArchive, PersonalProfile(), ScoringProfile(), FamilyPlan()),
            { null },
            { "NA" },
            today,
        ).filterIsInstance<Proposal.Service>().map { it.period }
        assertEquals(2, services.size)
        val byStart = services.associateBy { it.start }
        assertEquals(AtaProfile.SCHOOL_COLLABORATOR, byStart[LocalDate.of(2023, 9, 1)]?.role)
        assertEquals(AtaProfile.ADMINISTRATIVE_ASSISTANT, byStart[LocalDate.of(2024, 9, 1)]?.role)
    }
}
