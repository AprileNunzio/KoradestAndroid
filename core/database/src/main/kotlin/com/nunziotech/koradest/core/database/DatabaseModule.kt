package com.nunziotech.koradest.core.database

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.nunziotech.koradest.core.database.dao.AbsenceDao
import com.nunziotech.koradest.core.database.dao.AuditLogDao
import com.nunziotech.koradest.core.database.dao.BudgetDao
import com.nunziotech.koradest.core.database.dao.ConsentDao
import com.nunziotech.koradest.core.database.dao.NoipaDao
import com.nunziotech.koradest.core.database.dao.RetentionDao
import com.nunziotech.koradest.core.database.dao.SchoolDao
import com.nunziotech.koradest.core.security.DatabasePassphraseProvider
import com.nunziotech.koradest.core.security.ErasableTargets
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import java.io.File
import javax.inject.Singleton
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun database(
        @ApplicationContext context: Context,
        passphraseProvider: DatabasePassphraseProvider,
    ): KoradestDatabase {
        System.loadLibrary("sqlcipher")
        val factory = LazyOpenHelperFactory(
            delegateFactory = { passphrase -> SupportOpenHelperFactory(passphrase, null, true) },
            passphrase = passphraseProvider::obtain,
        )
        return Room.databaseBuilder(context, KoradestDatabase::class.java, KoradestDatabase.Name)
            .openHelperFactory(factory)
            .addMigrations(AbsenceDetailsMigration, PayslipMessagesMigration)
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .build()
    }

    @Provides
    @IntoSet
    @ErasableTargets
    fun databaseDirectory(@ApplicationContext context: Context): File =
        checkNotNull(context.getDatabasePath(KoradestDatabase.Name).parentFile)

    @Provides fun schoolDao(db: KoradestDatabase): SchoolDao = db.schoolDao()

    @Provides fun absenceDao(db: KoradestDatabase): AbsenceDao = db.absenceDao()

    @Provides fun budgetDao(db: KoradestDatabase): BudgetDao = db.budgetDao()

    @Provides fun noipaDao(db: KoradestDatabase): NoipaDao = db.noipaDao()

    @Provides fun consentDao(db: KoradestDatabase): ConsentDao = db.consentDao()

    @Provides fun auditLogDao(db: KoradestDatabase): AuditLogDao = db.auditLogDao()

    @Provides fun retentionDao(db: KoradestDatabase): RetentionDao = db.retentionDao()
}
