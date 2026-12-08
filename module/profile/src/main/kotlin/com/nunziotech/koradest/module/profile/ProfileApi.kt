package com.nunziotech.koradest.module.profile

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface ProfileStore {
    fun observe(): Flow<PersonalProfile?>
    suspend fun write(profile: PersonalProfile): Outcome<Unit>
    suspend fun erase(): Outcome<Unit>
}

interface ProfileApi {
    fun observe(): Flow<PersonalProfile>
    fun observeCompleteness(): Flow<ProfileCompleteness>
    fun observeDocumentAlerts(): Flow<List<DocumentAlert>>
    suspend fun updateIdentity(identity: Identity): Outcome<Unit>
    suspend fun updateResidence(address: Address): Outcome<Unit>
    suspend fun updateDomicile(address: Address): Outcome<Unit>
    suspend fun updateContacts(contacts: Contacts): Outcome<Unit>
    suspend fun upsertDocument(document: IdentityDocument): Outcome<Unit>
    suspend fun removeDocument(id: String): Outcome<Unit>
    suspend fun upsertEducation(title: EducationTitle): Outcome<Unit>
    suspend fun removeEducation(id: String): Outcome<Unit>
    suspend fun upsertBankAccount(account: BankAccountRef): Outcome<Unit>
    suspend fun removeBankAccount(id: String): Outcome<Unit>
    suspend fun upsertDependent(dependent: Dependent): Outcome<Unit>
    suspend fun removeDependent(id: String): Outcome<Unit>
    suspend fun updateFamilyCare(status: FamilyCareStatus): Outcome<Unit>
    suspend fun updateNotes(notes: String): Outcome<Unit>
    suspend fun erase(): Outcome<Unit>
}

class DefaultProfileApi(
    private val store: ProfileStore,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ProfileApi {
    private val writeLock = Mutex()

    private fun today(): LocalDate = LocalDate.now(clock)

    override fun observe(): Flow<PersonalProfile> = store.observe().map { it ?: PersonalProfile() }

    override fun observeCompleteness(): Flow<ProfileCompleteness> = observe().map(ProfileAnalyzer::completeness)

    override fun observeDocumentAlerts(): Flow<List<DocumentAlert>> =
        observe().map { ProfileAnalyzer.documentAlerts(it, today()) }

    override suspend fun updateIdentity(identity: Identity): Outcome<Unit> =
        mutate(ProfileValidator.identity(identity, today())) { current ->
            val sanitizedCare = when (identity.sex) {
                Sex.MALE -> current.familyCare.copy(
                    isPregnant = false,
                    isHighRiskPregnancy = false,
                    expectedDueDate = null,
                )
                Sex.FEMALE -> current.familyCare.copy(expectingChildAsFather = false)
                null -> current.familyCare
            }
            current.copy(
                identity = identity.copy(fiscalCode = FiscalCode.normalize(identity.fiscalCode)),
                familyCare = sanitizedCare,
            )
        }

    override suspend fun updateResidence(address: Address): Outcome<Unit> =
        mutate(ProfileValidator.address(address, "residence")) { it.copy(residence = address) }

    override suspend fun updateDomicile(address: Address): Outcome<Unit> =
        mutate(ProfileValidator.address(address, "domicile")) { it.copy(domicile = address) }

    override suspend fun updateContacts(contacts: Contacts): Outcome<Unit> =
        mutate(ProfileValidator.contacts(contacts)) { it.copy(contacts = contacts) }

    override suspend fun upsertDocument(document: IdentityDocument): Outcome<Unit> =
        mutate(ProfileValidator.document(document)) { it.copy(documents = it.documents.upsert(document) { d -> d.id }) }

    override suspend fun removeDocument(id: String): Outcome<Unit> =
        mutate(null) { it.copy(documents = it.documents.filterNot { d -> d.id == id }) }

    override suspend fun upsertEducation(title: EducationTitle): Outcome<Unit> =
        mutate(ProfileValidator.education(title, today())) { it.copy(education = it.education.upsert(title) { e -> e.id }) }

    override suspend fun removeEducation(id: String): Outcome<Unit> =
        mutate(null) { it.copy(education = it.education.filterNot { e -> e.id == id }) }

    override suspend fun upsertBankAccount(account: BankAccountRef): Outcome<Unit> =
        mutate(ProfileValidator.bankAccount(account)) {
            it.copy(bankAccounts = it.bankAccounts.upsert(account.copy(iban = Iban.normalize(account.iban))) { b -> b.id })
        }

    override suspend fun removeBankAccount(id: String): Outcome<Unit> =
        mutate(null) { it.copy(bankAccounts = it.bankAccounts.filterNot { b -> b.id == id }) }

    override suspend fun upsertDependent(dependent: Dependent): Outcome<Unit> =
        mutate(ProfileValidator.dependent(dependent, today())) {
            it.copy(dependents = it.dependents.upsert(dependent.copy(fiscalCode = FiscalCode.normalize(dependent.fiscalCode))) { d -> d.id })
        }

    override suspend fun removeDependent(id: String): Outcome<Unit> =
        mutate(null) { it.copy(dependents = it.dependents.filterNot { d -> d.id == id }) }

    override suspend fun updateFamilyCare(status: FamilyCareStatus): Outcome<Unit> =
        mutate(null) { it.copy(familyCare = status) }

    override suspend fun updateNotes(notes: String): Outcome<Unit> =
        mutate(if (notes.length > ProfileValidator.MaxNotesLength) AppError.Validation("notes") else null) { it.copy(notes = notes) }

    override suspend fun erase(): Outcome<Unit> = writeLock.withLock {
        store.erase()
    }

    private suspend fun mutate(
        error: AppError.Validation?,
        transform: (PersonalProfile) -> PersonalProfile,
    ): Outcome<Unit> {
        if (error != null) return Outcome.Failure(error)
        return writeLock.withLock {
            store.write(transform(currentFromStore()))
        }
    }

    private suspend fun currentFromStore(): PersonalProfile =
        store.observe().firstOrNull() ?: PersonalProfile()

    private fun <T> List<T>.upsert(item: T, key: (T) -> String): List<T> {
        val k = key(item)
        return if (any { key(it) == k }) map { if (key(it) == k) item else it } else this + item
    }
}
