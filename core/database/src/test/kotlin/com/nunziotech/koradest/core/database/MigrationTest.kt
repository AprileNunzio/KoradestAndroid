package com.nunziotech.koradest.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MigrationTest {

    @Test
    fun versionOneDataSurvivesTheUpgrade() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = context.getDatabasePath("migration.db")
        checkNotNull(file.parentFile).mkdirs()
        createVersionOne(file)
        val database = Room.databaseBuilder(context, KoradestDatabase::class.java, file.name)
            .addMigrations(AbsenceDetailsMigration, PayslipMessagesMigration)
            .allowMainThreadQueries()
            .build()
        val absences = database.absenceDao().observeAll().first().map { it.toModel() }.associateBy { it.id }
        assertEquals(setOf("unpaid", "sick"), absences.keys)
        assertEquals(true, absences.getValue("unpaid").excludedFromService)
        assertEquals(false, absences.getValue("sick").excludedFromService)
        assertEquals("P1", absences.getValue("sick").certificateProtocol)
        assertEquals(0, absences.getValue("sick").hours)
        database.close()
    }

    private fun createVersionOne(file: File) {
        val schema = JSONObject(
            File("schemas/com.nunziotech.koradest.core.database.KoradestDatabase/1.json").readText(),
        ).getJSONObject("database")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val entities = schema.getJSONArray("entities")
            repeat(entities.length()) { index ->
                val entity = entities.getJSONObject(index)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace(Placeholder, table))
                val indices = entity.optJSONArray("indices")
                repeat(indices?.length() ?: 0) { position ->
                    val sql = checkNotNull(indices).getJSONObject(position).getString("createSql")
                    db.execSQL(sql.replace(Placeholder, table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            repeat(setup.length()) { db.execSQL(setup.getString(it)) }
            db.execSQL("INSERT INTO absence VALUES ('unpaid', 'UNPAID_LEAVE', 1, 2, '', '')")
            db.execSQL("INSERT INTO absence VALUES ('sick', 'SICK_LEAVE', 3, 4, 'P1', '')")
            db.version = 1
        }
    }

    private companion object {
        const val Placeholder = "\${TABLE_NAME}"
    }
}
