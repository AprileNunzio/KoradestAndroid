package com.nunziotech.koradest.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal object AbsenceDetailsMigration : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("hours", "documented", "excludedFromService").forEach { column ->
            db.execSQL("ALTER TABLE absence ADD COLUMN `$column` INTEGER NOT NULL DEFAULT 0")
        }
        db.execSQL("UPDATE absence SET excludedFromService = 1 WHERE category = 'UNPAID_LEAVE'")
    }
}

internal object PayslipMessagesMigration : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE payslip ADD COLUMN `messageSummary` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE payslip ADD COLUMN `messageIdsEncoded` TEXT NOT NULL DEFAULT ''")
    }
}
