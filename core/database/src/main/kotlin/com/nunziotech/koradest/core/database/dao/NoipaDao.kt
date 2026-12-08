package com.nunziotech.koradest.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.nunziotech.koradest.core.database.entity.NoipaProfileEntity
import com.nunziotech.koradest.core.database.entity.PayslipEntity
import com.nunziotech.koradest.core.database.entity.PayslipLineEntity
import com.nunziotech.koradest.core.database.entity.TaxCertificateEntity
import com.nunziotech.koradest.core.database.entity.UpcomingPaymentEntity
import kotlinx.coroutines.flow.Flow

data class PayslipWithLines(
    @Embedded val payslip: PayslipEntity,
    @Relation(parentColumn = "id", entityColumn = "payslipId") val lines: List<PayslipLineEntity>,
)

@Dao
abstract class NoipaDao {
    @Query("SELECT * FROM noipa_profile WHERE id = 1")
    abstract fun observeProfile(): Flow<NoipaProfileEntity?>

    @Transaction
    @Query("SELECT * FROM payslip ORDER BY referenceKey DESC, id")
    abstract fun observePayslips(): Flow<List<PayslipWithLines>>

    @Transaction
    @Query("SELECT * FROM payslip WHERE id = :id")
    abstract suspend fun getPayslip(id: String): PayslipWithLines?

    @Transaction
    @Query("SELECT * FROM payslip ORDER BY referenceKey DESC, id")
    abstract suspend fun getAllPayslips(): List<PayslipWithLines>

    @Query("SELECT * FROM tax_certificate ORDER BY taxYear DESC, id")
    abstract fun observeCertificates(): Flow<List<TaxCertificateEntity>>

    @Query("SELECT * FROM tax_certificate ORDER BY taxYear DESC, id")
    abstract suspend fun getAllCertificates(): List<TaxCertificateEntity>

    @Query("SELECT * FROM upcoming_payment ORDER BY payableEpochDay, installment")
    abstract fun observeUpcomingPayments(): Flow<List<UpcomingPaymentEntity>>

    @Query("SELECT * FROM upcoming_payment ORDER BY payableEpochDay, installment")
    abstract suspend fun getAllUpcomingPayments(): List<UpcomingPaymentEntity>

    @Query("SELECT * FROM noipa_profile WHERE id = 1")
    abstract suspend fun getProfile(): NoipaProfileEntity?

    @Query("UPDATE payslip SET pdfStored = :stored WHERE id = :id")
    abstract suspend fun setPdfStored(id: String, stored: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertProfile(entity: NoipaProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertPayslips(entities: List<PayslipEntity>)

    @Insert
    protected abstract suspend fun insertLines(entities: List<PayslipLineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertCertificates(entities: List<TaxCertificateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertUpcoming(entities: List<UpcomingPaymentEntity>)

    @Query("DELETE FROM payslip_line WHERE payslipId IN (:ids)")
    protected abstract suspend fun deleteLines(ids: List<String>)

    @Query("DELETE FROM upcoming_payment")
    protected abstract suspend fun clearUpcoming()

    @Query("DELETE FROM noipa_profile")
    abstract suspend fun clearProfile()

    @Query("DELETE FROM payslip")
    abstract suspend fun clearPayslips()

    @Query("DELETE FROM tax_certificate")
    abstract suspend fun clearCertificates()

    @Query("SELECT id FROM payslip WHERE pdfStored = 1")
    abstract suspend fun storedPdfIds(): List<String>

    @Transaction
    open suspend fun upsertProfile(entity: NoipaProfileEntity) {
        insertProfile(entity)
    }

    @Transaction
    open suspend fun upsertPayslips(payslips: List<PayslipWithLines>) {
        if (payslips.isEmpty()) return
        val storedPdfs = storedPdfIds().toSet()
        val ids = payslips.map { it.payslip.id }
        ids.chunked(SqlVariableChunk).forEach { deleteLines(it) }
        insertPayslips(payslips.map { it.payslip.copy(pdfStored = it.payslip.id in storedPdfs) })
        insertLines(payslips.flatMap { it.lines })
    }

    @Transaction
    open suspend fun upsertCertificates(certificates: List<TaxCertificateEntity>) {
        if (certificates.isEmpty()) return
        insertCertificates(certificates)
    }

    @Transaction
    open suspend fun replaceSnapshot(
        profile: NoipaProfileEntity?,
        payslips: List<PayslipWithLines>,
        certificates: List<TaxCertificateEntity>,
        upcoming: List<UpcomingPaymentEntity>,
    ) {
        val storedPdfs = storedPdfIds().toSet()
        if (profile != null) insertProfile(profile)
        val ids = payslips.map { it.payslip.id }
        ids.chunked(SqlVariableChunk).forEach { deleteLines(it) }
        insertPayslips(payslips.map { it.payslip.copy(pdfStored = it.payslip.id in storedPdfs) })
        insertLines(payslips.flatMap { it.lines })
        insertCertificates(certificates)
        clearUpcoming()
        insertUpcoming(upcoming)
    }

    @Transaction
    open suspend fun clearAll() {
        clearUpcoming()
        clearCertificates()
        clearPayslips()
        clearProfile()
    }

    private companion object {
        const val SqlVariableChunk = 500
    }
}
