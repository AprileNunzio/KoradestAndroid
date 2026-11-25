package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.auditLogEntity
import com.nunziotech.koradest.core.database.dao.AbsenceDao
import com.nunziotech.koradest.core.database.dao.AuditLogDao
import com.nunziotech.koradest.core.database.dao.ConsentDao
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.database.toModel
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.ConsentRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.AuditLogEntry
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import dagger.Lazy
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
internal class RoomAuditRepository @Inject constructor(
    private val dao: AuditLogDao,
    private val clock: Clock,
) : AuditRepository {
    override fun observeRecent(limit: Int): Flow<List<AuditLogEntry>> =
        dao.observeRecent(limit).map { list -> list.map { it.toModel() } }

    override suspend fun record(action: AuditAction, subject: String) {
        dao.insert(auditLogEntity(clock.instant(), action, subject))
    }
}

@Singleton
internal class RoomConsentRepository @Inject constructor(
    private val consents: ConsentDao,
    private val absences: AbsenceDao,
    private val noipa: Lazy<NoipaRepository>,
    private val audit: AuditRepository,
    private val clock: Clock,
) : ConsentRepository {

    override fun observeAll(): Flow<List<ConsentRecord>> = consents.observeAll().map { list -> list.map { it.toModel() } }

    override suspend fun isGranted(type: ConsentType): Boolean =
        consents.getAll().any { it.type == type.name && it.granted }

    override suspend fun set(type: ConsentType, granted: Boolean): Outcome<Unit> {
        val stored = guardedStorage {
            consents.upsert(ConsentRecord(type, granted, clock.instant(), PolicyVersion).toEntity())
        }
        if (stored is Outcome.Failure) return stored
        audit.record(if (granted) AuditAction.CONSENT_GRANTED else AuditAction.CONSENT_REVOKED, type.name)
        if (!granted) withdraw(type)
        return Outcome.Success(Unit)
    }

    private suspend fun withdraw(type: ConsentType) {
        when (type) {
            ConsentType.HEALTH_DATA ->
                absences.deleteByCategories(AbsenceCategory.entries.filter { it.isHealthData }.map { it.name })
            ConsentType.PAYROLL_SYNC -> noipa.get().signOut()
        }
    }

    companion object {
        const val PolicyVersion = 1
    }
}
