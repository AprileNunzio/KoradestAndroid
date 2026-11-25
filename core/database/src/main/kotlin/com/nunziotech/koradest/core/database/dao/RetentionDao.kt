package com.nunziotech.koradest.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction

@Dao
abstract class RetentionDao {
    @Query("DELETE FROM absence WHERE endEpochDay < :cutoffEpochDay")
    protected abstract suspend fun purgeAbsences(cutoffEpochDay: Long): Int

    @Query("DELETE FROM budget_entry WHERE epochDay < :cutoffEpochDay")
    protected abstract suspend fun purgeBudget(cutoffEpochDay: Long): Int

    @Query("DELETE FROM payslip WHERE referenceKey < :cutoffReferenceKey")
    protected abstract suspend fun purgePayslips(cutoffReferenceKey: Int): Int

    @Query("DELETE FROM tax_certificate WHERE taxYear < :cutoffYear")
    protected abstract suspend fun purgeCertificates(cutoffYear: Int): Int

    @Query("SELECT id FROM payslip WHERE referenceKey < :cutoffReferenceKey")
    abstract suspend fun payslipIdsBefore(cutoffReferenceKey: Int): List<String>

    @Transaction
    open suspend fun purgeBefore(cutoffEpochDay: Long, cutoffReferenceKey: Int, cutoffYear: Int): Int =
        purgeAbsences(cutoffEpochDay) +
            purgeBudget(cutoffEpochDay) +
            purgePayslips(cutoffReferenceKey) +
            purgeCertificates(cutoffYear)
}
