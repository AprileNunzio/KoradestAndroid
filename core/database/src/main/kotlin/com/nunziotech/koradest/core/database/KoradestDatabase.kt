package com.nunziotech.koradest.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.nunziotech.koradest.core.database.dao.AbsenceDao
import com.nunziotech.koradest.core.database.dao.AuditLogDao
import com.nunziotech.koradest.core.database.dao.BudgetDao
import com.nunziotech.koradest.core.database.dao.ConsentDao
import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.database.dao.RetentionDao
import com.nunziotech.koradest.core.database.dao.SchoolDao
import com.nunziotech.koradest.core.database.entity.AbsenceEntity
import com.nunziotech.koradest.core.database.entity.AuditLogEntity
import com.nunziotech.koradest.core.database.entity.BudgetEntryEntity
import com.nunziotech.koradest.core.database.entity.ConsentEntity
import com.nunziotech.koradest.core.database.entity.NoipaProfileEntity
import com.nunziotech.koradest.core.database.entity.PayslipEntity
import com.nunziotech.koradest.core.database.entity.PayslipLineEntity
import com.nunziotech.koradest.core.database.entity.SalaryConfigEntity
import com.nunziotech.koradest.core.database.entity.SchoolProfileEntity
import com.nunziotech.koradest.core.database.entity.TaxCertificateEntity
import com.nunziotech.koradest.core.database.entity.UpcomingPaymentEntity

@Database(
    entities = [
        SchoolProfileEntity::class,
        AbsenceEntity::class,
        BudgetEntryEntity::class,
        SalaryConfigEntity::class,
        NoipaProfileEntity::class,
        PayslipEntity::class,
        PayslipLineEntity::class,
        TaxCertificateEntity::class,
        UpcomingPaymentEntity::class,
        ConsentEntity::class,
        AuditLogEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class KoradestDatabase : RoomDatabase() {
    abstract fun schoolDao(): SchoolDao
    abstract fun absenceDao(): AbsenceDao
    abstract fun budgetDao(): BudgetDao
    abstract fun noipaDao(): NoipaDao
    abstract fun consentDao(): ConsentDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun retentionDao(): RetentionDao

    companion object {
        const val Name = "koradest.db"
    }
}
