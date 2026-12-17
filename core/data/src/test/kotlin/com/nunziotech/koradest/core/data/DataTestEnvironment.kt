package com.nunziotech.koradest.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import com.nunziotech.koradest.core.database.KoradestDatabase
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.NoipaProfile
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.core.network.NoipaApi
import com.nunziotech.koradest.core.network.NoipaSessionStore
import com.nunziotech.koradest.core.network.WebSession
import com.nunziotech.koradest.core.security.AeadCipher
import com.nunziotech.koradest.core.security.KeysetVault
import com.nunziotech.koradest.core.security.MasterAeadProvider
import com.nunziotech.koradest.core.security.SecurePreferences
import com.nunziotech.koradest.core.security.StreamingFileCipher
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

internal class FakeNoipaApi : NoipaApi {
    var payslips: Outcome<List<Payslip>> = Outcome.Success(emptyList())
    var pdf: Outcome<ByteArray> = Outcome.Success(ByteArray(0))
    var pdfDownloads = 0
    var school: List<SchoolPayrollRow> = emptyList()

    override suspend fun profile(): Outcome<NoipaProfile?> = Outcome.Success(null)
    override suspend fun payslips(): Outcome<List<Payslip>> = payslips
    override suspend fun certificates(): Outcome<List<TaxCertificate>> = Outcome.Success(emptyList())
    override suspend fun personalRecords(): Outcome<List<NoipaRecord>> = Outcome.Success(emptyList())
    override suspend fun certificatePdf(certificateId: String): Outcome<ByteArray> = pdf
    override suspend fun salaryHistory(): Outcome<List<AnnualSalary>> = Outcome.Success(emptyList())
    override suspend fun schoolHistory(years: List<Int>): Outcome<List<SchoolPayrollRow>> = Outcome.Success(school)
    override suspend fun paymentDetails(references: List<PaymentReference>): Outcome<List<PaymentDetail>> =
        Outcome.Success(emptyList())
    override suspend fun payslipPdf(payslipId: String): Outcome<ByteArray> {
        pdfDownloads++
        return pdf
    }
}

internal class FakeWebSession : WebSession {
    var cookie: String? = "JSESSIONID=abc"
    var cleared = 0

    override suspend fun captureCookieHeader(): String? = cookie
    override suspend fun clearWebState() {
        cleared++
    }
}

internal class DataTestEnvironment(root: File) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val aead: Aead

    val clock: Clock = Clock.fixed(Instant.parse("2026-10-15T10:00:00Z"), ZoneOffset.UTC)
    val database: KoradestDatabase
    val preferences: SecurePreferences
    val secureDirectory = File(root, "secure")
    val streamingCipher: StreamingFileCipher
    val api = FakeNoipaApi()
    val webSession = FakeWebSession()
    val sessions: NoipaSessionStore
    val audit: RoomAuditRepository
    val archive: NoipaArchiveStore

    init {
        AeadConfig.register()
        aead = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, RegistryConfiguration.get())
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, KoradestDatabase::class.java).allowMainThreadQueries().build()
        preferences = SecurePreferences(
            PreferenceDataStoreFactory.create(scope = scope) { File(root, "prefs.preferences_pb") },
            AeadCipher(aead),
        )
        streamingCipher = StreamingFileCipher(
            KeysetVault(File(root, "keysets"), MasterAeadProvider { aead }).streamingAead("files"),
        )
        sessions = NoipaSessionStore(preferences, clock)
        audit = RoomAuditRepository(database.auditLogDao(), clock)
        archive = NoipaArchiveStore(streamingCipher, secureDirectory)
    }

    fun noipa() = NoipaRepositoryImpl(
        api,
        sessions,
        webSession,
        database.noipaDao(),
        streamingCipher,
        secureDirectory,
        audit,
        clock,
        archive,
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Unconfined),
        kotlinx.coroutines.Dispatchers.Unconfined,
    )

    fun consents(noipaRepository: NoipaRepository) = RoomConsentRepository(
        database.consentDao(),
        database.absenceDao(),
        dagger.Lazy { noipaRepository },
        audit,
        clock,
    )

    fun close() {
        database.close()
        scope.cancel()
    }
}

internal fun payslip(id: String, month: YearMonth = YearMonth.of(2026, 9), net: Long = 150_000L) = Payslip(
    id = id,
    indexName = "idx-$id",
    referenceMonth = month,
    netCents = net,
    grossCents = net + 40_000L,
    deductionsCents = 40_000L,
    issueType = "Ordinaria",
    administration = "Ministero",
    producedOn = month.atDay(10),
    payableOn = month.atDay(23),
    earnings = listOf(PayslipLine("001", "Stipendio tabellare", net + 40_000L)),
    deductions = listOf(PayslipLine("R01", "IRPEF", 40_000L)),
    pdfStored = false,
)

internal val UnauthorizedFailure = Outcome.Failure(AppError.Unauthorized)
