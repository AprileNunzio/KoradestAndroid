package com.nunziotech.koradest.feature.home

import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaField
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaRecordKind
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.feature.home.autofill.AutoFill
import com.nunziotech.koradest.feature.home.autofill.AutoFillSources
import com.nunziotech.koradest.feature.home.autofill.Proposal
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.PersonalProfile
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
}
