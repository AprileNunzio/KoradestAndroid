@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.module.profile

import com.nunziotech.koradest.core.model.LocalDateSerializer
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

enum class Sex { FEMALE, MALE }

enum class MaritalStatus { SINGLE, MARRIED, CIVIL_UNION, COHABITING, SEPARATED, DIVORCED, WIDOWED }

enum class DocumentType { IDENTITY_CARD, PASSPORT, DRIVING_LICENCE, RESIDENCE_PERMIT }

enum class EducationLevel {
    MIDDLE_SCHOOL,
    PROFESSIONAL_QUALIFICATION,
    HIGH_SCHOOL_DIPLOMA,
    BACHELOR,
    MASTER,
    POSTGRADUATE,
}

@Serializable
data class Identity(
    val firstName: String = "",
    val lastName: String = "",
    val sex: Sex? = null,
    val birthDate: LocalDate? = null,
    val birthPlace: String = "",
    val birthProvince: String = "",
    val fiscalCode: String = "",
    val citizenship: String = "",
    val maritalStatus: MaritalStatus? = null,
) {
    override fun toString(): String = "Identity(redacted)"
}

@Serializable
data class Address(
    val street: String = "",
    val streetNumber: String = "",
    val postalCode: String = "",
    val city: String = "",
    val province: String = "",
) {
    val isEmpty: Boolean
        get() = street.isBlank() && streetNumber.isBlank() && postalCode.isBlank() && city.isBlank() && province.isBlank()

    override fun toString(): String = "Address(redacted)"
}

@Serializable
data class Contacts(
    val email: String = "",
    val certifiedEmail: String = "",
    val mobile: String = "",
    val landline: String = "",
) {
    override fun toString(): String = "Contacts(redacted)"
}

@Serializable
data class IdentityDocument(
    val id: String,
    val type: DocumentType,
    val number: String,
    val issuer: String,
    val issuedOn: LocalDate,
    val expiresOn: LocalDate,
) {
    override fun toString(): String = "IdentityDocument(redacted)"
}

@Serializable
data class EducationTitle(
    val id: String,
    val level: EducationLevel,
    val name: String,
    val institution: String,
    val year: Int,
    val grade: String = "",
) {
    override fun toString(): String = "EducationTitle(redacted)"
}

@Serializable
data class BankAccountRef(
    val id: String,
    val holder: String,
    val iban: String,
    val bankName: String = "",
) {
    override fun toString(): String = "BankAccountRef(redacted)"
}

@Serializable
data class Dependent(
    val id: String,
    val firstName: String,
    val lastName: String,
    val birthDate: LocalDate,
    val relationship: Relationship,
    val fiscalCode: String = "",
    val taxDependent: Boolean = false,
    val hasLaw104: Boolean = false,
    val cohabiting: Boolean = true,
) {
    override fun toString(): String = "Dependent(redacted)"
}

enum class Relationship { SPOUSE, CHILD, PARENT, OTHER }

@Serializable
data class FamilyCareStatus(
    val personalLaw104: Boolean = false,
    val isPregnant: Boolean = false,
    val isHighRiskPregnancy: Boolean = false,
    val expectedDueDate: LocalDate? = null,
    val expectingChildAsFather: Boolean = false,
)

@Serializable
data class PersonalProfile(
    val identity: Identity = Identity(),
    val residence: Address = Address(),
    val domicile: Address = Address(),
    val contacts: Contacts = Contacts(),
    val documents: List<IdentityDocument> = emptyList(),
    val education: List<EducationTitle> = emptyList(),
    val bankAccounts: List<BankAccountRef> = emptyList(),
    val dependents: List<Dependent> = emptyList(),
    val familyCare: FamilyCareStatus = FamilyCareStatus(),
    val notes: String = "",
) {
    override fun toString(): String = "PersonalProfile(redacted)"
}
