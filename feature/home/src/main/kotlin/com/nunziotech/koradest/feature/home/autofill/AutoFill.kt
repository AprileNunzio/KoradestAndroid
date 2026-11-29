package com.nunziotech.koradest.feature.home.autofill

import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.model.Account
import com.nunziotech.koradest.core.model.AccountKind
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaRecordKind
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.module.profile.Address
import com.nunziotech.koradest.module.profile.Contacts
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.PersonalProfile
import com.nunziotech.koradest.module.profile.ProfileValidator
import com.nunziotech.koradest.module.schools.Management
import com.nunziotech.koradest.module.schools.School
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import java.time.LocalDate
import java.util.Locale

sealed interface Proposal {
    val id: String

    data class Name(val identity: Identity) : Proposal {
        override val id: String get() = "identity"
    }

    data class Residence(val address: Address) : Proposal {
        override val id: String get() = "residence"
    }

    data class Domicile(val address: Address) : Proposal {
        override val id: String get() = "domicile"
    }

    data class Reach(val contacts: Contacts) : Proposal {
        override val id: String get() = "contacts"
    }

    data class Service(val period: ServicePeriod) : Proposal {
        override val id: String get() = period.id
    }

    data class SalaryAccount(val account: Account) : Proposal {
        override val id: String get() = "account"
    }
}

data class AutoFillSources(
    val noipa: NoipaSnapshot,
    val archive: NoipaArchive,
    val profile: PersonalProfile,
    val scoring: ScoringProfile,
    val plan: FamilyPlan,
)

object AutoFill {

    private val Roles = listOf(
        "assistente amm" to AtaProfile.ADMINISTRATIVE_ASSISTANT,
        "assistente tec" to AtaProfile.TECHNICAL_ASSISTANT,
        "cuoco" to AtaProfile.COOK,
        "infermier" to AtaProfile.NURSE,
        "guardarob" to AtaProfile.WARDROBE_KEEPER,
        "agrari" to AtaProfile.FARM_OPERATOR,
        "operatore scol" to AtaProfile.SCHOOL_OPERATOR,
        "collaboratore" to AtaProfile.SCHOOL_COLLABORATOR,
    )
    private val Teaching = listOf("docente", "insegnante", "professore")

    fun proposals(
        sources: AutoFillSources,
        school: (String) -> School?,
        provinceCode: (String) -> String,
        today: LocalDate,
    ): List<Proposal> = listOfNotNull(
        name(sources, today),
        address(sources, NoipaRecordKind.RESIDENCE, sources.profile.residence, provinceCode)?.let(Proposal::Residence),
        address(sources, NoipaRecordKind.DOMICILE, sources.profile.domicile, provinceCode)?.let(Proposal::Domicile),
        contacts(sources),
    ) + services(sources, school) + listOfNotNull(account(sources, today))

    private fun name(sources: AutoFillSources, today: LocalDate): Proposal? {
        val identity = sources.profile.identity
        if (identity.firstName.isNotBlank() || identity.lastName.isNotBlank()) return null
        val words = sources.noipa.profile?.displayName.orEmpty().trim().split(Regex("\\s+")).map(::title)
        if (words.size < 2) return null
        val filled = identity.copy(firstName = words.first(), lastName = words.drop(1).joinToString(" "))
        return Proposal.Name(filled).takeIf { ProfileValidator.identity(filled, today) == null }
    }

    private fun address(
        sources: AutoFillSources,
        kind: NoipaRecordKind,
        current: Address,
        provinceCode: (String) -> String,
    ): Address? {
        if (!current.isEmpty) return null
        val street = field(sources, kind, NoipaFieldKey.ADDRESS)
        val city = field(sources, kind, NoipaFieldKey.CITY)
        if (street.isBlank() || city.isBlank()) return null
        val postcode = field(sources, kind, NoipaFieldKey.POSTCODE).takeIf { it.length == 5 && it.all(Char::isDigit) }
        val province = field(sources, kind, NoipaFieldKey.PROVINCE)
        val code = if (province.length == 2) province.uppercase() else provinceCode(province)
        return Address(
            street = title(street),
            postalCode = postcode.orEmpty(),
            city = title(city),
            province = code,
        ).takeIf { ProfileValidator.address(it, kind.name) == null }
    }

    private fun contacts(sources: AutoFillSources): Proposal? {
        val current = sources.profile.contacts
        val email = field(sources, NoipaRecordKind.CONTACTS, NoipaFieldKey.EMAIL).lowercase()
        val phone = field(sources, NoipaRecordKind.CONTACTS, NoipaFieldKey.PHONE).filterNot(Char::isWhitespace)
        var filled = current
        if (current.email.isBlank() && email.isNotBlank()) {
            val candidate = filled.copy(email = email)
            if (ProfileValidator.contacts(candidate) == null) filled = candidate
        }
        if (phone.isNotBlank() && current.mobile.isBlank() && current.landline.isBlank()) {
            val candidate = if (phone.removePrefix("+39").startsWith("3")) {
                filled.copy(mobile = phone)
            } else {
                filled.copy(landline = phone)
            }
            if (ProfileValidator.contacts(candidate) == null) filled = candidate
        }
        return Proposal.Reach(filled).takeIf { filled != current }
    }

    private fun services(sources: AutoFillSources, school: (String) -> School?): List<Proposal> {
        val known = sources.scoring.services.map { it.start to it.end }.toSet()
        val qualification = (
            sources.archive.records.filter { it.kind == NoipaRecordKind.EMPLOYMENT }
                .flatMap { it.fields }
                .filter { it.key == NoipaFieldKey.QUALIFICATION }
                .joinToString(" ") { it.value } + " " + sources.noipa.profile?.qualification.orEmpty()
            ).lowercase()
        val teacher = Teaching.any { it in qualification }
        val role = Roles.firstOrNull { it.first in qualification }?.second ?: sources.scoring.target
        return SchoolRecords.contracts(sources.archive.school)
            .filterNot { (it.start to it.end) in known }
            .distinctBy { it.start to it.end }
            .map { contract ->
                val found = school(contract.schoolCode)
                val hours = contract.weeklyHours.substringBefore(':').toIntOrNull()
                    ?.takeIf { it in 1..ServicePeriod.FullTimeHours } ?: ServicePeriod.FullTimeHours
                Proposal.Service(
                    ServicePeriod(
                        id = "noipa:${contract.start}:${contract.end}",
                        kind = if (teacher) ServiceKind.OTHER_SCHOOL else ServiceKind.PROFILE_SPECIFIC,
                        role = role.takeUnless { teacher },
                        sector = if (found?.management == Management.PRIVATE_EQUALIZED) {
                            SchoolSector.NON_STATE
                        } else {
                            SchoolSector.STATE
                        },
                        start = contract.start,
                        end = contract.end,
                        schoolCode = found?.code.orEmpty(),
                        schoolName = found?.name ?: contract.schoolCode,
                        contract = contractType(contract),
                        weeklyHours = hours,
                        notes = contract.kind.take(200),
                    ),
                )
            }
    }

    fun contractType(contract: SchoolContract): ContractType {
        val kind = contract.kind.lowercase()
        return when {
            "indeterminato" in kind -> ContractType.PERMANENT
            contract.end.monthValue == 8 && contract.end.dayOfMonth == 31 -> ContractType.FIXED_TERM_UNTIL_31_AUGUST
            contract.end.monthValue == 6 && contract.end.dayOfMonth == 30 -> ContractType.FIXED_TERM_UNTIL_30_JUNE
            else -> ContractType.SHORT_SUBSTITUTION
        }
    }

    private fun account(sources: AutoFillSources, today: LocalDate): Proposal? {
        if (sources.plan.accounts.any { it.receivesNoipa }) return null
        val latest = sources.archive.payments
            .filter { it.accountLastFour.length == 4 }
            .maxByOrNull { it.reference.installment }
        val digits = latest?.accountLastFour ?: sources.noipa.profile?.ibanLastFour.orEmpty()
        if (digits.length != 4 || digits.any { !it.isDigit() }) return null
        if (sources.plan.accounts.any { it.lastFour == digits }) return null
        val bank = title(latest?.bank.orEmpty())
        return Proposal.SalaryAccount(
            Account(
                id = "noipa-account",
                name = bank.ifBlank { "NoiPA $digits" },
                kind = AccountKind.CHECKING,
                openingCents = 0L,
                openingDate = today,
                bank = bank,
                lastFour = digits,
                receivesNoipa = true,
            ),
        )
    }

    private fun field(sources: AutoFillSources, kind: NoipaRecordKind, key: NoipaFieldKey): String =
        sources.archive.records.firstOrNull { it.kind == kind }?.fields?.firstOrNull { it.key == key }?.value
            .orEmpty().trim()

    private fun title(raw: String): String = raw.trim().lowercase(Locale.ITALIAN).split(' ')
        .joinToString(" ") { word -> word.replaceFirstChar { it.titlecase(Locale.ITALIAN) } }
}
