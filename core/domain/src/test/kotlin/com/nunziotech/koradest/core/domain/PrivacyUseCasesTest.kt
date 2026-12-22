package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.calc.AppLockPolicy
import com.nunziotech.koradest.core.domain.repository.ExportRepository
import com.nunziotech.koradest.core.domain.repository.RetentionRepository
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.domain.usecase.ApplyRetentionUseCase
import com.nunziotech.koradest.core.domain.usecase.ExportDataUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AppSettings
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.ExportFormat
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.RetentionPolicy
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override fun observe(): Flow<AppSettings> = state
    override suspend fun update(transform: (AppSettings) -> AppSettings): Outcome<Unit> {
        state.value = transform(state.value)
        return Outcome.Success(Unit)
    }
}

private class FakeRetentionRepository(private val purged: Int) : RetentionRepository {
    var cutoff: LocalDate? = null
    override suspend fun purgeBefore(cutoff: LocalDate): Outcome<Int> {
        this.cutoff = cutoff
        return Outcome.Success(purged)
    }
}

private class FakeExportRepository : ExportRepository {
    var calls = 0
    override suspend fun export(format: ExportFormat, passphrase: CharArray, sink: OutputStream): Outcome<Unit> {
        calls++
        return Outcome.Success(Unit)
    }
}

class PrivacyUseCasesTest {

    private val clock = Clock.fixed(Instant.parse("2026-11-25T10:00:00Z"), ZoneOffset.UTC)

    @Test
    fun retentionDisabledDoesNothing() = runBlocking {
        val repository = FakeRetentionRepository(purged = 5)
        val audit = FakeAuditRepository()
        val outcome = ApplyRetentionUseCase(FakeSettingsRepository(), repository, audit, clock)()
        assertEquals(Outcome.Success(0), outcome)
        assertEquals(null, repository.cutoff)
        assertTrue(audit.actions.isEmpty())
    }

    @Test
    fun retentionPurgesBeforeCutoffAndAudits() = runBlocking {
        val repository = FakeRetentionRepository(purged = 3)
        val audit = FakeAuditRepository()
        val settings = FakeSettingsRepository(AppSettings(retention = RetentionPolicy(5)))
        val outcome = ApplyRetentionUseCase(settings, repository, audit, clock)()
        assertEquals(Outcome.Success(3), outcome)
        assertEquals(LocalDate.of(2021, 11, 25), repository.cutoff)
        assertEquals(listOf(AuditAction.RETENTION_PURGE to "before:2021-11-25"), audit.actions)
    }

    @Test
    fun retentionWithNothingToPurgeIsNotAudited() = runBlocking {
        val audit = FakeAuditRepository()
        val settings = FakeSettingsRepository(AppSettings(retention = RetentionPolicy(1)))
        ApplyRetentionUseCase(settings, FakeRetentionRepository(purged = 0), audit, clock)()
        assertTrue(audit.actions.isEmpty())
    }

    @Test
    fun shortPassphraseIsRejectedAndWiped() = runBlocking {
        val repository = FakeExportRepository()
        val passphrase = "short".toCharArray()
        val outcome = ExportDataUseCase(repository)(ExportFormat.JSON, passphrase, ByteArrayOutputStream())
        assertEquals(Outcome.Failure(AppError.Validation("passphrase")), outcome)
        assertEquals(0, repository.calls)
        assertTrue(passphrase.all { it == '\u0000' })
    }

    @Test
    fun validPassphraseIsForwarded() = runBlocking {
        val repository = FakeExportRepository()
        val outcome = ExportDataUseCase(repository)(ExportFormat.PDF, "a long passphrase".toCharArray(), ByteArrayOutputStream())
        assertEquals(Outcome.Success(Unit), outcome)
        assertEquals(1, repository.calls)
    }

    @Test
    fun appLockPolicy() {
        val now = Instant.parse("2026-11-25T10:00:00Z")
        assertFalse(AppLockPolicy.requiresUnlock(false, true, null, now, 30))
        assertFalse(AppLockPolicy.requiresUnlock(true, false, null, now, 30))
        assertTrue(AppLockPolicy.requiresUnlock(true, true, null, now, 30))
        assertFalse(AppLockPolicy.requiresUnlock(true, true, now.minusSeconds(10), now, 30))
        assertTrue(AppLockPolicy.requiresUnlock(true, true, now.minusSeconds(30), now, 30))
        assertTrue(AppLockPolicy.requiresUnlock(true, true, now.minusSeconds(1), now, 0))
        assertTrue(AppLockPolicy.requiresUnlock(true, true, now.plusSeconds(5), now, 300))
    }
}
