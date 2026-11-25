package com.nunziotech.koradest.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nunziotech.koradest.core.database.entity.AbsenceEntity
import com.nunziotech.koradest.core.database.entity.AuditLogEntity
import com.nunziotech.koradest.core.database.entity.BudgetEntryEntity
import com.nunziotech.koradest.core.database.entity.ConsentEntity
import com.nunziotech.koradest.core.database.entity.SalaryConfigEntity
import com.nunziotech.koradest.core.database.entity.SchoolProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolDao {
    @Query("SELECT * FROM school_profile WHERE id = 1")
    fun observe(): Flow<SchoolProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SchoolProfileEntity)

    @Query("DELETE FROM school_profile")
    suspend fun clear()
}

@Dao
interface AbsenceDao {
    @Query("SELECT * FROM absence ORDER BY startEpochDay DESC, id")
    fun observeAll(): Flow<List<AbsenceEntity>>

    @Query("SELECT * FROM absence ORDER BY startEpochDay DESC, id")
    suspend fun getAll(): List<AbsenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AbsenceEntity)

    @Query("DELETE FROM absence WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM absence WHERE category IN (:categories)")
    suspend fun deleteByCategories(categories: List<String>)

    @Query("DELETE FROM absence")
    suspend fun clear()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budget_entry ORDER BY epochDay DESC, id")
    fun observeAll(): Flow<List<BudgetEntryEntity>>

    @Query("SELECT * FROM budget_entry ORDER BY epochDay DESC, id")
    suspend fun getAll(): List<BudgetEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BudgetEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<BudgetEntryEntity>)

    @Query("DELETE FROM budget_entry WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM budget_entry")
    suspend fun clear()

    @Query("SELECT * FROM salary_config WHERE id = 1")
    fun observeSalaryConfig(): Flow<SalaryConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSalaryConfig(entity: SalaryConfigEntity)

    @Query("DELETE FROM salary_config")
    suspend fun clearSalaryConfig()
}

@Dao
interface ConsentDao {
    @Query("SELECT * FROM consent")
    fun observeAll(): Flow<List<ConsentEntity>>

    @Query("SELECT * FROM consent")
    suspend fun getAll(): List<ConsentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ConsentEntity)

    @Query("DELETE FROM consent")
    suspend fun clear()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_log ORDER BY timestampEpochMilli DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_log ORDER BY timestampEpochMilli, id")
    suspend fun getAll(): List<AuditLogEntity>

    @Insert
    suspend fun insert(entity: AuditLogEntity)

    @Query("DELETE FROM audit_log WHERE timestampEpochMilli < :cutoffEpochMilli")
    suspend fun deleteBefore(cutoffEpochMilli: Long): Int

    @Query("DELETE FROM audit_log")
    suspend fun clear()
}
