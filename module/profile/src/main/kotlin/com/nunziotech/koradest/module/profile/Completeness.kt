package com.nunziotech.koradest.module.profile

import java.time.LocalDate

enum class ProfileSection { IDENTITY, RESIDENCE, CONTACTS, DOCUMENTS, EDUCATION, BANK }

data class SectionStatus(val section: ProfileSection, val complete: Boolean, val missing: List<String>)

data class ProfileCompleteness(val sections: List<SectionStatus>) {
    val percent: Int
        get() = if (sections.isEmpty()) 0 else sections.count { it.complete } * 100 / sections.size
}

data class DocumentAlert(val documentId: String, val daysToExpiry: Long, val expired: Boolean)

object ProfileAnalyzer {
    const val ExpiryWarningDays = 90L

    fun completeness(profile: PersonalProfile): ProfileCompleteness {
        val identityMissing = buildList {
            if (profile.identity.firstName.isBlank()) add("firstName")
            if (profile.identity.lastName.isBlank()) add("lastName")
            if (profile.identity.birthDate == null) add("birthDate")
            if (profile.identity.birthPlace.isBlank()) add("birthPlace")
            if (profile.identity.fiscalCode.isBlank()) add("fiscalCode")
        }
        val residenceMissing = buildList {
            if (profile.residence.street.isBlank()) add("street")
            if (profile.residence.postalCode.isBlank()) add("postalCode")
            if (profile.residence.city.isBlank()) add("city")
            if (profile.residence.province.isBlank()) add("province")
        }
        val contactsMissing = buildList {
            if (profile.contacts.email.isBlank()) add("email")
            if (profile.contacts.mobile.isBlank()) add("mobile")
        }
        return ProfileCompleteness(
            listOf(
                SectionStatus(ProfileSection.IDENTITY, identityMissing.isEmpty(), identityMissing),
                SectionStatus(ProfileSection.RESIDENCE, residenceMissing.isEmpty(), residenceMissing),
                SectionStatus(ProfileSection.CONTACTS, contactsMissing.isEmpty(), contactsMissing),
                SectionStatus(ProfileSection.DOCUMENTS, profile.documents.isNotEmpty(), if (profile.documents.isEmpty()) listOf("document") else emptyList()),
                SectionStatus(ProfileSection.EDUCATION, profile.education.isNotEmpty(), if (profile.education.isEmpty()) listOf("education") else emptyList()),
                SectionStatus(ProfileSection.BANK, profile.bankAccounts.isNotEmpty(), if (profile.bankAccounts.isEmpty()) listOf("iban") else emptyList()),
            ),
        )
    }

    fun documentAlerts(profile: PersonalProfile, today: LocalDate): List<DocumentAlert> =
        profile.documents
            .map { DocumentAlert(it.id, java.time.temporal.ChronoUnit.DAYS.between(today, it.expiresOn), it.expiresOn.isBefore(today)) }
            .filter { it.expired || it.daysToExpiry <= ExpiryWarningDays }
            .sortedBy { it.daysToExpiry }

    fun age(birthDate: LocalDate, today: LocalDate): Int = java.time.Period.between(birthDate, today).years
}
