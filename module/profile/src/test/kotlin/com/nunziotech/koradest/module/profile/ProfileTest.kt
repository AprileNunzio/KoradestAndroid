package com.nunziotech.koradest.module.profile

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class MemoryStore : ProfileStore {
    val state = MutableStateFlow<PersonalProfile?>(null)
    override fun observe(): Flow<PersonalProfile?> = state
    override suspend fun write(profile: PersonalProfile): Outcome<Unit> {
        state.value = profile
        return Outcome.Success(Unit)
    }
    override suspend fun erase(): Outcome<Unit> {
        state.value = null
        return Outcome.Success(Unit)
    }
}

class ProfileTest {
    private val clock = Clock.fixed(LocalDate.of(2027, 3, 1).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val today = LocalDate.of(2027, 3, 1)
    private val male = "RSSMRA85T10A562S"
    private val female = "RSSMRA85T50A562W"

    @Test
    fun fiscalCodeChecksum() {
        assertTrue(FiscalCode.isValid(male))
        assertTrue(FiscalCode.isValid(" rssmra85t10a562s "))
        assertFalse(FiscalCode.isValid("RSSMRA85T10A562X"))
        assertFalse(FiscalCode.isValid("RSSMRA85T10A562"))
    }

    @Test
    fun fiscalCodeDecoding() {
        assertEquals(LocalDate.of(1985, 12, 10) to Sex.MALE, FiscalCode.birthDateAndSex(male, 2027))
        assertEquals(LocalDate.of(1985, 12, 10) to Sex.FEMALE, FiscalCode.birthDateAndSex(female, 2027))
        assertNull(FiscalCode.birthDateAndSex("RSSMRA85T10A562X", 2027))
    }

    @Test
    fun identityMustMatchFiscalCode() {
        val ok = Identity("Mario", "Rossi", Sex.MALE, LocalDate.of(1985, 12, 10), fiscalCode = male)
        assertNull(ProfileValidator.identity(ok, today))
        assertEquals(AppError.Validation("fiscalCode"), ProfileValidator.identity(ok.copy(sex = Sex.FEMALE), today))
        assertEquals(AppError.Validation("fiscalCode"), ProfileValidator.identity(ok.copy(birthDate = LocalDate.of(1990, 1, 1)), today))
        assertEquals(AppError.Validation("firstName"), ProfileValidator.identity(ok.copy(firstName = " "), today))
    }

    @Test
    fun ibanValidation() {
        assertTrue(Iban.isValidItalian("IT60 X054 2811 1010 0000 0123 456"))
        assertFalse(Iban.isValidItalian("IT61X0542811101000000123456"))
        assertFalse(Iban.isValidItalian("DE89370400440532013000"))
    }

    @Test
    fun contactAndAddressValidation() {
        assertNull(ProfileValidator.contacts(Contacts(email = "a.b@example.it", mobile = "+39 333 1234567")))
        assertEquals(AppError.Validation("email"), ProfileValidator.contacts(Contacts(email = "bad")))
        assertEquals(AppError.Validation("mobile"), ProfileValidator.contacts(Contacts(mobile = "12345")))
        assertNull(ProfileValidator.address(Address(), "residence"))
        assertEquals(
            AppError.Validation("residence.postalCode"),
            ProfileValidator.address(Address("Via Roma", "1", "123", "Roma", "RM"), "residence"),
        )
    }

    @Test
    fun completenessAndAlerts() {
        val empty = ProfileAnalyzer.completeness(PersonalProfile())
        assertEquals(0, empty.percent)
        val profile = PersonalProfile(
            identity = Identity("Mario", "Rossi", birthDate = LocalDate.of(1985, 12, 10), birthPlace = "Milano", fiscalCode = male),
            documents = listOf(
                IdentityDocument("d1", DocumentType.IDENTITY_CARD, "AA1", "Comune", LocalDate.of(2017, 1, 1), LocalDate.of(2027, 4, 1)),
                IdentityDocument("d2", DocumentType.PASSPORT, "BB2", "Questura", LocalDate.of(2020, 1, 1), LocalDate.of(2030, 1, 1)),
            ),
        )
        assertEquals(33, ProfileAnalyzer.completeness(profile).percent)
        val alerts = ProfileAnalyzer.documentAlerts(profile, today)
        assertEquals(listOf("d1"), alerts.map { it.documentId })
        assertEquals(31L, alerts.single().daysToExpiry)
    }

    @Test
    fun apiRoundTripAndNormalization() = runTest {
        val api = DefaultProfileApi(MemoryStore(), clock)
        assertTrue(api.updateIdentity(Identity("Mario", "Rossi", fiscalCode = " rssmra85t10a562s ")) is Outcome.Success)
        assertEquals(male, api.observe().first().identity.fiscalCode)
        assertTrue(api.upsertBankAccount(BankAccountRef("b1", "Mario Rossi", "it60 x054 2811 1010 0000 0123 456")) is Outcome.Success)
        assertEquals("IT60X0542811101000000123456", api.observe().first().bankAccounts.single().iban)
        assertTrue(api.upsertBankAccount(BankAccountRef("b1", "Mario Rossi", "IT60X0542811101000000123456", "Banca")) is Outcome.Success)
        assertEquals(1, api.observe().first().bankAccounts.size)
        assertTrue(api.removeBankAccount("b1") is Outcome.Success)
        assertTrue(api.observe().first().bankAccounts.isEmpty())
    }

    @Test
    fun apiRejectsInvalidAndEraseClears() = runTest {
        val store = MemoryStore()
        val api = DefaultProfileApi(store, clock)
        assertEquals(
            Outcome.Failure(AppError.Validation("bank.iban")),
            api.upsertBankAccount(BankAccountRef("b1", "Mario", "IT00")),
        )
        assertNull(store.state.value)
        api.updateNotes("nota")
        assertEquals("nota", api.observe().first().notes)
        api.erase()
        assertEquals(PersonalProfile(), api.observe().first())
    }

    @Test
    fun sensitiveDataIsNotPrintable() {
        val profile = PersonalProfile(identity = Identity("Mario", "Rossi", fiscalCode = male))
        assertFalse(profile.toString().contains("Mario"))
        assertFalse(profile.identity.toString().contains(male))
    }
}
