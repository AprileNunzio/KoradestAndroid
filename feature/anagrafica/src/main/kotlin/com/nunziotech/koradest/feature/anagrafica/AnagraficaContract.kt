package com.nunziotech.koradest.feature.anagrafica

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.module.profile.Address
import com.nunziotech.koradest.module.profile.Contacts
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.PersonalProfile
import com.nunziotech.koradest.module.profile.ProfileCompleteness
import com.nunziotech.koradest.module.profile.ProfileSection

data class AnagraficaUiState(
    val loading: Boolean = true,
    val profile: PersonalProfile = PersonalProfile(),
    val completeness: ProfileCompleteness = ProfileCompleteness(emptyList()),
    val identity: Identity = Identity(),
    val residence: Address = Address(),
    val domicile: Address = Address(),
    val domicileDiffersFromResidence: Boolean = false,
    val contacts: Contacts = Contacts(),
    val notes: String = "",
    val noipaAvailable: Boolean = false,
    val noipaImportCount: Int? = null,
    val invalidFields: Set<String> = emptySet(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val failure: AppError? = null,
) {
    val personalCompletenessPercent: Int
        get() {
            val personal = completeness.sections.filter {
                it.section in setOf(ProfileSection.IDENTITY, ProfileSection.RESIDENCE, ProfileSection.CONTACTS)
            }
            return if (personal.isEmpty()) 0 else personal.count { it.complete } * 100 / personal.size
        }
}

sealed interface AnagraficaEvent {
    data class IdentityChanged(val value: Identity) : AnagraficaEvent
    data class ResidenceChanged(val value: Address) : AnagraficaEvent
    data class DomicileDiffersChanged(val differs: Boolean) : AnagraficaEvent
    data class DomicileChanged(val value: Address) : AnagraficaEvent
    data class ContactsChanged(val value: Contacts) : AnagraficaEvent
    data class NotesChanged(val value: String) : AnagraficaEvent
    data object ImportFromNoipa : AnagraficaEvent
    data object Save : AnagraficaEvent
    data object FeedbackShown : AnagraficaEvent
}
