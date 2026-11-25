package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.database.dao.AbsenceDao
import com.nunziotech.koradest.core.database.dao.BudgetDao
import com.nunziotech.koradest.core.database.dao.SchoolDao
import com.nunziotech.koradest.core.database.toEntity
import com.nunziotech.koradest.core.database.toModel
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.SchoolRepository
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SalaryConfig
import com.nunziotech.koradest.core.model.SchoolProfile
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
internal class RoomSchoolRepository @Inject constructor(private val dao: SchoolDao) : SchoolRepository {
    override fun observe(): Flow<SchoolProfile?> = dao.observe().map { it?.toModel() }
    override suspend fun save(profile: SchoolProfile): Outcome<Unit> = guardedStorage { dao.upsert(profile.toEntity()) }
}

@Singleton
internal class RoomAbsenceRepository @Inject constructor(private val dao: AbsenceDao) : AbsenceRepository {
    override fun observeAll(): Flow<List<Absence>> = dao.observeAll().map { list -> list.map { it.toModel() } }
    override suspend fun save(absence: Absence): Outcome<Unit> = guardedStorage { dao.upsert(absence.toEntity()) }
    override suspend fun delete(id: String): Outcome<Unit> = guardedStorage { dao.delete(id) }
}

@Singleton
internal class RoomBudgetRepository @Inject constructor(private val dao: BudgetDao) : BudgetRepository {
    override fun observeEntries(): Flow<List<BudgetEntry>> = dao.observeAll().map { list -> list.map { it.toModel() } }
    override fun observeSalaryConfig(): Flow<SalaryConfig?> = dao.observeSalaryConfig().map { it?.toModel() }
    override suspend fun saveEntry(entry: BudgetEntry): Outcome<Unit> = guardedStorage { dao.upsert(entry.toEntity()) }
    override suspend fun deleteEntry(id: String): Outcome<Unit> = guardedStorage { dao.delete(id) }
    override suspend fun saveSalaryConfig(config: SalaryConfig): Outcome<Unit> =
        guardedStorage { dao.upsertSalaryConfig(config.toEntity()) }
}
