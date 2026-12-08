package com.nunziotech.koradest.feature.anagrafica

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ComplianceIssue
import com.nunziotech.koradest.module.profile.Address
import com.nunziotech.koradest.module.profile.Contacts
import com.nunziotech.koradest.module.profile.Dependent
import com.nunziotech.koradest.module.profile.DocumentAlert
import com.nunziotech.koradest.module.profile.FamilyCareStatus
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.IdentityDocument
import com.nunziotech.koradest.module.profile.PersonalProfile
import com.nunziotech.koradest.module.profile.ProfileCompleteness
import com.nunziotech.koradest.module.profile.ProfileSection
import java.time.LocalDate

enum class AnagraficaTab { PERSONAL, FAMILY, DOCUMENTS }

data class AnagraficaUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val selectedTab: AnagraficaTab = AnagraficaTab.PERSONAL,
    val profile: PersonalProfile = PersonalProfile(),
    val completeness: ProfileCompleteness = ProfileCompleteness(emptyList()),
    val documentAlerts: List<DocumentAlert> = emptyList(),
    val issues: List<ComplianceIssue> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val identity: Identity = Identity(),
    val residence: Address = Address(),
    val domicile: Address = Address(),
    val domicileDiffersFromResidence: Boolean = false,
    val contacts: Contacts = Contacts(),
    val familyCare: FamilyCareStatus = FamilyCareStatus(),
    val notes: String = "",
    val noipaAvailable: Boolean = false,
    val noipaImportCount: Int? = null,
    val invalidFields: Set<String> = emptySet(),
    val failure: AppError? = null,
    val saved: Boolean = false,
) {
    val personalCompletenessPercent: Int
        get() {
            val personal = completeness.sections.filter {
                it.section in setOf(ProfileSection.IDENTITY, ProfileSection.RESIDENCE, ProfileSection.CONTACTS)
            }
            return if (personal.isEmpty()) 0 else personal.count { it.complete } * 100 / personal.size
        }

    val expiredDocumentsCount: Int
        get() = documentAlerts.count { it.expired }

    val expiringDocumentsCount: Int
        get() = documentAlerts.count { !it.expired }
}

sealed interface AnagraficaEvent {
    data class TabSelected(val tab: AnagraficaTab) : AnagraficaEvent
    data class IdentityChanged(val value: Identity) : AnagraficaEvent
    data class ResidenceChanged(val value: Address) : AnagraficaEvent
    data class DomicileDiffersChanged(val differs: Boolean) : AnagraficaEvent
    data class DomicileChanged(val value: Address) : AnagraficaEvent
    data class ContactsChanged(val value: Contacts) : AnagraficaEvent
    data class FamilyCareChanged(val value: FamilyCareStatus) : AnagraficaEvent
    data class AddDependent(val dependent: Dependent) : AnagraficaEvent
    data class RemoveDependent(val id: String) : AnagraficaEvent
    data class AddDocument(val document: IdentityDocument) : AnagraficaEvent
    data class RemoveDocument(val id: String) : AnagraficaEvent
    data class NotesChanged(val value: String) : AnagraficaEvent
    data object ImportFromNoipa : AnagraficaEvent
    data object Save : AnagraficaEvent
    data object FeedbackShown : AnagraficaEvent
}
