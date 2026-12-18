package com.nunziotech.koradest.core.database

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper

internal class LazyOpenHelperFactory(
    private val delegateFactory: (ByteArray) -> SupportSQLiteOpenHelper.Factory,
    private val passphrase: () -> ByteArray,
) : SupportSQLiteOpenHelper.Factory {

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper =
        LazyOpenHelper(configuration.name) { writeAheadLogging ->
            delegateFactory(passphrase()).create(configuration).also { helper ->
                writeAheadLogging?.let(helper::setWriteAheadLoggingEnabled)
            }
        }
}

internal class LazyOpenHelper(
    override val databaseName: String?,
    source: (writeAheadLogging: Boolean?) -> SupportSQLiteOpenHelper,
) : SupportSQLiteOpenHelper {

    private var writeAheadLogging: Boolean? = null
    private val delegateHolder = lazy { source(writeAheadLogging) }

    override val writableDatabase: SupportSQLiteDatabase
        get() = delegateHolder.value.writableDatabase

    override val readableDatabase: SupportSQLiteDatabase
        get() = delegateHolder.value.readableDatabase

    override fun setWriteAheadLoggingEnabled(enabled: Boolean) {
        if (delegateHolder.isInitialized()) {
            delegateHolder.value.setWriteAheadLoggingEnabled(enabled)
        } else {
            writeAheadLogging = enabled
        }
    }

    override fun close() {
        if (delegateHolder.isInitialized()) delegateHolder.value.close()
    }
}
