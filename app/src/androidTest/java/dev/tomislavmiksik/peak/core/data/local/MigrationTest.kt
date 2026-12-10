package dev.tomislavmiksik.peak.core.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Builds a version 3 database from its exported schema (app/schemas, packaged as test assets),
 * then opens it with the app's Room setup. Room validates every table against the version 4
 * schema when it opens a migrated database, so a wrong migration fails here.
 *
 * Not `MigrationTestHelper`: room-testing needs a newer kotlinx.serialization than the app pins.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val dbName = "migration-test"

    @Before
    fun deleteOld() {
        context.deleteDatabase(dbName)
    }

    @After
    fun deleteAfter() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun migrate3To4_keepsUserAndMeasurements_andAddsRegimenTables() = runBlocking {
        createVersion3 { db ->
            db.execSQL(
                "INSERT INTO user (id, name, goalSteps, goalCalories, goalActiveMinutes, " +
                    "weightUnit, lengthUnit, createdAt) VALUES (1, 'Ana', 9000, 500, 30, 'KG', 'CM', 0)"
            )
            db.execSQL(
                "INSERT INTO measurement (date, timestamp, type, value, createdAt) " +
                    "VALUES (20431, 0, 'WEIGHT', 82.5, 0)"
            )
        }

        val db = Room.databaseBuilder(context, PeakDatabase::class.java, dbName)
            .addMigrations(*ALL_MIGRATIONS)
            .build()
        try {
            // Data from version 3 is still there, so the database was migrated, not wiped.
            assertEquals("Ana", db.userDao().getUserSync()?.name)
            val weights = db.measurementDao().getByTypeSync(MeasurementType.WEIGHT)
            assertEquals(listOf(82.5f), weights.map { it.value })

            db.regimenDao().save(
                Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10),
                listOf(DayType(DayType.TRAINING, null, 7, 5, 2, 1700, 170, 75, 0)),
            )
            assertEquals(25, db.regimenDao().observeRegimen().first()?.proteinBlockGrams)
            assertEquals(
                listOf(DayType.TRAINING),
                db.regimenDao().observeDayTypes().first().map { it.id },
            )
        } finally {
            db.close()
        }
    }

    private fun createVersion3(seed: (SupportSQLiteDatabase) -> Unit) {
        val schema = instrumentation.context.assets
            .open("dev.tomislavmiksik.peak.core.data.local.PeakDatabase/3.json")
            .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    val entities = schema.getJSONArray("entities")
                    for (i in 0 until entities.length()) {
                        val entity = entities.getJSONObject(i)
                        val table = entity.getString("tableName")
                        db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                        val indices = entity.optJSONArray("indices") ?: continue
                        for (j in 0 until indices.length()) {
                            db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                        }
                    }
                    val setup = schema.getJSONArray("setupQueries")
                    for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
                    seed(db)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.close()
    }
}
