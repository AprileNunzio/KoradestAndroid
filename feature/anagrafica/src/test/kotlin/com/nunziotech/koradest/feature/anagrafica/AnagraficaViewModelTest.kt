package com.nunziotech.koradest.feature.anagrafica

import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaField
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaRecordKind
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.module.profile.Address
import com.nunziotech.koradest.module.profile.DefaultProfileApi
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.MaritalStatus
import com.nunziotech.koradest.module.profile.PersonalProfile
import com.nunziotech.koradest.module.profile.ProfileStore
import com.nunziotech.koradest.module.profile.Sex
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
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

private class FakeNoipaRepository(
    initialSnapshot: NoipaSnapshot = NoipaSnapshot(null, emptyList(), emptyList(), emptyList()),
    initialArchive: NoipaArchive = NoipaArchive(),
) : NoipaRepository {
    val snapshot = MutableStateFlow(initialSnapshot)
    val archive = MutableStateFlow(initialArchive)
    override fun observeSnapshot(): Flow<NoipaSnapshot> = snapshot
    override fun observeArchive(): Flow<NoipaArchive> = archive
    override suspend fun paymentDetail(reference: PaymentReference): Outcome<Unit> = Outcome.Success(Unit)
    override fun observeSession(): Flow<SessionState> = MutableStateFlow(SessionState.SignedOut)
    override suspend fun captureSession(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun signOut(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun sync(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun payslipPdf(payslip: Payslip): Outcome<ByteArray> = Outcome.Success(ByteArray(0))
    override suspend fun certificatePdf(certificate: TaxCertificate): Outcome<ByteArray> = Outcome.Success(ByteArray(0))
}

@OptIn(ExperimentalCoroutinesApi::class)
class AnagraficaViewModelTest {

    private val fixedClock: Clock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC)
    private lateinit var store: MemoryStore
    private lateinit var noipa: FakeNoipaRepository
    private lateinit var viewModel: AnagraficaViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        store = MemoryStore()
        noipa = FakeNoipaRepository()
        viewModel = AnagraficaViewModel(DefaultProfileApi(store), noipa, fixedClock)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsEmptyAndLoadedWithDomicileHiddenByDefault() {
        val state = viewModel.state.value
        assertFalse(state.loading)
        assertFalse(state.domicileDiffersFromResidence)
        assertFalse(state.noipaAvailable)
        assertEquals(0, state.personalCompletenessPercent)
    }

    @Test
    fun invalidFiscalCodeIsReportedAndNotSaved() {
        viewModel.onEvent(AnagraficaEvent.IdentityChanged(Identity("Mario", "Rossi", fiscalCode = "RSSMRA85T10A562X")))
        viewModel.onEvent(AnagraficaEvent.Save)
        val state = viewModel.state.value
        assertEquals(setOf("fiscalCode"), state.invalidFields)
        assertFalse(state.saved)
        assertEquals("", state.profile.identity.firstName)
    }

    @Test
    fun validSavePersistsAndMarksSaved() {
        viewModel.onEvent(AnagraficaEvent.IdentityChanged(Identity("Mario", "Rossi", fiscalCode = "RSSMRA85T10A562S")))
        viewModel.onEvent(AnagraficaEvent.Save)
        val state = viewModel.state.value
        assertTrue(state.saved)
        assertEquals("Mario", state.profile.identity.firstName)
        viewModel.onEvent(AnagraficaEvent.FeedbackShown)
        assertFalse(viewModel.state.value.saved)
    }

    @Test
    fun turningOffDomicileDiffersClearsDomicileAndDoesNotSaveIt() {
        viewModel.onEvent(AnagraficaEvent.IdentityChanged(Identity("Mario", "Rossi")))
        viewModel.onEvent(
            AnagraficaEvent.ResidenceChanged(
                Address(street = "Via Roma", streetNumber = "1", postalCode = "80100", city = "Napoli", province = "NA"),
            ),
        )
        viewModel.onEvent(AnagraficaEvent.DomicileDiffersChanged(true))
        assertTrue(viewModel.state.value.domicileDiffersFromResidence)
        viewModel.onEvent(
            AnagraficaEvent.DomicileChanged(
                Address(street = "Via Milano", streetNumber = "10", postalCode = "20100", city = "Milano", province = "MI"),
            ),
        )
        viewModel.onEvent(AnagraficaEvent.DomicileDiffersChanged(false))
        assertFalse(viewModel.state.value.domicileDiffersFromResidence)
        assertTrue(viewModel.state.value.domicile.isEmpty)

        viewModel.onEvent(AnagraficaEvent.Save)
        assertTrue(viewModel.state.value.saved)
        assertTrue(viewModel.state.value.profile.domicile.isEmpty)
    }

    @Test
    fun importsMaximumPersonalDataFromNoipaIncludingDecodedFiscalCodeAndDistinctDomicile() {
        val populatedNoipa = FakeNoipaRepository(
            initialSnapshot = NoipaSnapshot(
                profile = NoipaProfile("MARIO ROSSI", "", "AA", "MIM", "1234"),
                payslips = emptyList(),
                certificates = emptyList(),
                upcomingPayments = emptyList(),
            ),
            initialArchive = NoipaArchive(
                records = listOf(
                    NoipaRecord(
                        kind = NoipaRecordKind.IDENTITY,
                        title = "",
                        fields = listOf(
                            NoipaField(NoipaFieldKey.FISCAL_CODE, "RSSMRA85T10A562S"),
                            NoipaField(NoipaFieldKey.BIRTH_PLACE, "BARI"),
                            NoipaField(NoipaFieldKey.BIRTH_PROVINCE, "BARI"),
                            NoipaField(NoipaFieldKey.CITIZENSHIP, "ITALIANA"),
                            NoipaField(NoipaFieldKey.MARITAL_STATUS, "CONIUGATO"),
                        ),
                    ),
                    NoipaRecord(
                        kind = NoipaRecordKind.RESIDENCE,
                        title = "",
                        fields = listOf(
                            NoipaField(NoipaFieldKey.ADDRESS, "VIA ROMA 12"),
                            NoipaField(NoipaFieldKey.POSTCODE, "70121"),
                            NoipaField(NoipaFieldKey.CITY, "BARI"),
                            NoipaField(NoipaFieldKey.PROVINCE, "BARI"),
                        ),
                    ),
                    NoipaRecord(
                        kind = NoipaRecordKind.DOMICILE,
                        title = "",
                        fields = listOf(
                            NoipaField(NoipaFieldKey.ADDRESS, "CORSO ITALIA"),
                            NoipaField(NoipaFieldKey.STREET_NUMBER, "45"),
                            NoipaField(NoipaFieldKey.POSTCODE, "20122"),
                            NoipaField(NoipaFieldKey.CITY, "MILANO"),
                            NoipaField(NoipaFieldKey.PROVINCE, "MILANO"),
                        ),
                    ),
                    NoipaRecord(
                        kind = NoipaRecordKind.CONTACTS,
                        title = "",
                        fields = listOf(
                            NoipaField(NoipaFieldKey.EMAIL, "mario.rossi@example.it"),
                            NoipaField(NoipaFieldKey.PEC, "mario.rossi@pec.it"),
                            NoipaField(NoipaFieldKey.MOBILE, "+39 333 1234567"),
                            NoipaField(NoipaFieldKey.PHONE, "080 5551234"),
                        ),
                    ),
                ),
            ),
        )
        val vm = AnagraficaViewModel(DefaultProfileApi(MemoryStore()), populatedNoipa, fixedClock)
        val state = vm.state.value

        assertTrue(state.noipaAvailable)
        assertEquals("Mario", state.identity.firstName)
        assertEquals("Rossi", state.identity.lastName)
        assertEquals("RSSMRA85T10A562S", state.identity.fiscalCode)
        assertEquals(LocalDate.of(1985, 12, 10), state.identity.birthDate)
        assertEquals(Sex.MALE, state.identity.sex)
        assertEquals("Bari", state.identity.birthPlace)
        assertEquals("BA", state.identity.birthProvince)
        assertEquals("Italiana", state.identity.citizenship)
        assertEquals(MaritalStatus.MARRIED, state.identity.maritalStatus)

        assertEquals("Via Roma", state.residence.street)
        assertEquals("12", state.residence.streetNumber)
        assertEquals("70121", state.residence.postalCode)
        assertEquals("Bari", state.residence.city)
        assertEquals("BA", state.residence.province)

        assertTrue(state.domicileDiffersFromResidence)
        assertEquals("Corso Italia", state.domicile.street)
        assertEquals("45", state.domicile.streetNumber)
        assertEquals("MI", state.domicile.province)

        assertEquals("mario.rossi@example.it", state.contacts.email)
        assertEquals("mario.rossi@pec.it", state.contacts.certifiedEmail)
        assertEquals("+393331234567", state.contacts.mobile)
        assertEquals("0805551234", state.contacts.landline)
    }

    @Test
    fun keepsDomicileHiddenWhenNoipaDomicileMatchesResidence() {
        val sameAddress = listOf(
            NoipaField(NoipaFieldKey.ADDRESS, "VIA ROMA"),
            NoipaField(NoipaFieldKey.STREET_NUMBER, "12"),
            NoipaField(NoipaFieldKey.POSTCODE, "70121"),
            NoipaField(NoipaFieldKey.CITY, "BARI"),
            NoipaField(NoipaFieldKey.PROVINCE, "BA"),
        )
        val populatedNoipa = FakeNoipaRepository(
            initialArchive = NoipaArchive(
                records = listOf(
                    NoipaRecord(NoipaRecordKind.RESIDENCE, "", sameAddress),
                    NoipaRecord(NoipaRecordKind.DOMICILE, "", sameAddress),
                ),
            ),
        )
        val vm = AnagraficaViewModel(DefaultProfileApi(MemoryStore()), populatedNoipa, fixedClock)
        assertFalse(vm.state.value.domicileDiffersFromResidence)
        assertTrue(vm.state.value.domicile.isEmpty)
    }
}
