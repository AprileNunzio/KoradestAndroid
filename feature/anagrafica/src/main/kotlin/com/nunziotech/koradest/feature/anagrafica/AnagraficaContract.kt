package com.nunziotech.koradest.feature.anagrafica

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.module.profile.Address
import com.nunziotech.koradest.module.profile.BankAccountRef
import com.nunziotech.koradest.module.profile.Contacts
import com.nunziotech.koradest.module.profile.Dependent
import com.nunziotech.koradest.module.profile.DocumentAlert
import com.nunziotech.koradest.module.profile.EducationTitle
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.IdentityDocument
import com.nunziotech.koradest.module.profile.PersonalProfile
import com.nunziotech.koradest.module.profile.ProfileCompleteness

data class AnagraficaUiState(
    val loading: Boolean = true,
    val profile: PersonalProfile = PersonalProfile(),
    val completeness: ProfileCompleteness = ProfileCompleteness(emptyList()),
    val alerts: List<DocumentAlert> = emptyList(),
    val identity: Identity = Identity(),
    val residence: Address = Address(),
    val domicile: Address = Address(),
    val contacts: Contacts = Contacts(),
    val notes: String = "",
    val invalidFields: Set<String> = emptySet(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val failure: AppError? = null,
)

sealed interface AnagraficaEvent {
    data class IdentityChanged(val value: Identity) : AnagraficaEvent
    data class ResidenceChanged(val value: Address) : AnagraficaEvent
    data class DomicileChanged(val value: Address) : AnagraficaEvent
    data class ContactsChanged(val value: Contacts) : AnagraficaEvent
    data class NotesChanged(val value: String) : AnagraficaEvent
    data object Save : AnagraficaEvent
    data class AddDocument(val value: IdentityDocument) : AnagraficaEvent
    data class RemoveDocument(val id: String) : AnagraficaEvent
    data class AddEducation(val value: EducationTitle) : AnagraficaEvent
    data class RemoveEducation(val id: String) : AnagraficaEvent
    data class AddBankAccount(val value: BankAccountRef) : AnagraficaEvent
    data class RemoveBankAccount(val id: String) : AnagraficaEvent
    data class AddDependent(val value: Dependent) : AnagraficaEvent
    data class RemoveDependent(val id: String) : AnagraficaEvent
    data object FeedbackShown : AnagraficaEvent
}
