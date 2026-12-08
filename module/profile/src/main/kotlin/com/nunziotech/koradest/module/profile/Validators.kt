package com.nunziotech.koradest.module.profile

import com.nunziotech.koradest.core.model.AppError
import java.math.BigInteger
import java.time.LocalDate

object Iban {
    private val ItalianShape = Regex("^IT[0-9]{2}[A-Z][0-9]{10}[A-Z0-9]{12}$")

    fun normalize(raw: String): String = raw.filterNot(Char::isWhitespace).uppercase()

    fun isValidItalian(raw: String): Boolean {
        val iban = normalize(raw)
        if (!ItalianShape.matches(iban)) return false
        val rearranged = iban.substring(4) + iban.substring(0, 4)
        val numeric = buildString {
            rearranged.forEach { c -> if (c.isDigit()) append(c) else append(c - 'A' + 10) }
        }
        return BigInteger(numeric).mod(BigInteger.valueOf(97)) == BigInteger.ONE
    }
}

object ProfileValidator {
    private val Email = Regex("^[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")
    private val Mobile = Regex("^(\\+39)?3[0-9]{8,9}$")
    private val Landline = Regex("^(\\+39)?0[0-9]{5,10}$")
    private val Province = Regex("^[A-Z]{2}$")
    private val PostalCode = Regex("^[0-9]{5}$")
    const val MaxNameLength = 60
    const val MaxNotesLength = 2000

    fun identity(value: Identity, today: LocalDate): AppError.Validation? = when {
        value.firstName.isBlank() || value.firstName.length > MaxNameLength -> AppError.Validation("firstName")
        value.lastName.isBlank() || value.lastName.length > MaxNameLength -> AppError.Validation("lastName")
        value.birthDate != null && value.birthDate.isAfter(today) -> AppError.Validation("birthDate")
        value.birthProvince.isNotEmpty() && !Province.matches(value.birthProvince) -> AppError.Validation("birthProvince")
        value.fiscalCode.isNotBlank() && !FiscalCode.isValid(value.fiscalCode) -> AppError.Validation("fiscalCode")
        value.fiscalCode.isNotBlank() && !FiscalCode.matches(value.copy(fiscalCode = FiscalCode.normalize(value.fiscalCode)), today.year) ->
            AppError.Validation("fiscalCode")
        else -> null
    }

    fun address(value: Address, field: String): AppError.Validation? = when {
        value.isEmpty -> null
        value.postalCode.isNotEmpty() && !PostalCode.matches(value.postalCode) -> AppError.Validation("$field.postalCode")
        value.province.isNotEmpty() && !Province.matches(value.province) -> AppError.Validation("$field.province")
        value.street.isBlank() -> AppError.Validation("$field.street")
        value.city.isBlank() -> AppError.Validation("$field.city")
        else -> null
    }

    fun contacts(value: Contacts): AppError.Validation? = when {
        value.email.isNotBlank() && !Email.matches(value.email.trim()) -> AppError.Validation("email")
        value.certifiedEmail.isNotBlank() && !Email.matches(value.certifiedEmail.trim()) -> AppError.Validation("certifiedEmail")
        value.mobile.isNotBlank() && !Mobile.matches(value.mobile.filterNot(Char::isWhitespace)) -> AppError.Validation("mobile")
        value.landline.isNotBlank() && !Landline.matches(value.landline.filterNot(Char::isWhitespace)) -> AppError.Validation("landline")
        else -> null
    }

    fun document(value: IdentityDocument): AppError.Validation? = when {
        value.number.isBlank() || value.number.length > 30 -> AppError.Validation("document.number")
        value.issuer.isBlank() -> AppError.Validation("document.issuer")
        value.expiresOn.isBefore(value.issuedOn) -> AppError.Validation("document.expiresOn")
        else -> null
    }

    fun education(value: EducationTitle, today: LocalDate): AppError.Validation? = when {
        value.name.isBlank() -> AppError.Validation("education.name")
        value.institution.isBlank() -> AppError.Validation("education.institution")
        value.year !in 1930..today.year -> AppError.Validation("education.year")
        else -> null
    }

    fun bankAccount(value: BankAccountRef): AppError.Validation? = when {
        value.holder.isBlank() -> AppError.Validation("bank.holder")
        !Iban.isValidItalian(value.iban) -> AppError.Validation("bank.iban")
        else -> null
    }

    fun dependent(value: Dependent, today: LocalDate): AppError.Validation? = when {
        value.firstName.isBlank() || value.lastName.isBlank() -> AppError.Validation("dependent.name")
        value.birthDate.isAfter(today) -> AppError.Validation("dependent.birthDate")
        value.fiscalCode.isNotBlank() && !FiscalCode.isValid(value.fiscalCode) -> AppError.Validation("dependent.fiscalCode")
        else -> null
    }

    fun profile(value: PersonalProfile, today: LocalDate): AppError.Validation? =
        identity(value.identity, today)
            ?: address(value.residence, "residence")
            ?: address(value.domicile, "domicile")
            ?: contacts(value.contacts)
            ?: value.documents.firstNotNullOfOrNull(::document)
            ?: value.education.firstNotNullOfOrNull { education(it, today) }
            ?: value.bankAccounts.firstNotNullOfOrNull(::bankAccount)
            ?: value.dependents.firstNotNullOfOrNull { dependent(it, today) }
            ?: if (value.notes.length > MaxNotesLength) AppError.Validation("notes") else null
}
