package com.nunziotech.koradest.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.rules.ExternalResource

class DatabaseTestRule : ExternalResource() {
    lateinit var database: KoradestDatabase
        private set

    override fun before() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, KoradestDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    override fun after() {
        database.close()
    }
}
