package dev.tomislavmiksik.peak.core.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.BarcodeLink
import dev.tomislavmiksik.peak.core.data.local.entity.Food
import dev.tomislavmiksik.peak.core.data.local.entity.FoodSource
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMeal
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMealItem
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

/**
 * Builds an old database from its exported schema (app/schemas, packaged as test assets), then
 * opens it with the app's Room setup. Room validates every table against the current schema when
 * it opens a migrated database, so a wrong migration fails here.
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
    fun migrate3ToCurrent_keepsUserAndMeasurements_andAddsRegimenTables() = runBlocking {
        createVersion(3) { db ->
            db.execSQL(
                "INSERT INTO user (id, name, goalSteps, goalCalories, goalActiveMinutes, " +
                    "weightUnit, lengthUnit, createdAt) VALUES (1, 'Ana', 9000, 500, 30, 'KG', 'CM', 0)"
            )
            db.execSQL(
                "INSERT INTO measurement (date, timestamp, type, value, createdAt) " +
                    "VALUES (20431, 0, 'WEIGHT', 82.5, 0)"
            )
        }

        val db = openAppDatabase()
        try {
            // Data from version 3 is still there, so the database was migrated, not wiped.
            assertEquals("Ana", db.userDao().getUserSync()?.name)
            val weights = db.measurementDao().getByTypeSync(MeasurementType.WEIGHT)
            assertEquals(listOf(82.5f), weights.map { it.value })

            db.regimenDao().save(
                Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10),
                listOf(DayType(DayType.TRAINING, null, 7, 5, 2, 1700, 170, 75, 0)),
                LocalDate.of(2026, 12, 10),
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

    @Test
    fun migrate4To5_keepsTheRegimen_andAddsNutritionTables() = runBlocking {
        createVersion(4) { db ->
            db.execSQL(
                "INSERT INTO user (id, name, goalSteps, goalCalories, goalActiveMinutes, " +
                    "weightUnit, lengthUnit, createdAt) VALUES (1, 'Ana', 9000, 500, 30, 'KG', 'CM', 0)"
            )
            db.execSQL(
                "INSERT INTO regimen (id, proteinBlockGrams, carbBlockGrams, fatBlockGrams) " +
                    "VALUES (1, 25, 30, 10)"
            )
            db.execSQL(
                "INSERT INTO day_type (id, name, proteinBlocks, carbBlocks, fatBlocks, calcKcal, " +
                    "calcProteinGrams, calcCarbShare, sortOrder) " +
                    "VALUES ('training', NULL, 7, 5, 2, 1700, 170, 75, 0)"
            )
        }

        val db = openAppDatabase()
        try {
            // The version 4 data is unchanged, so the database was migrated, not wiped.
            assertEquals("Ana", db.userDao().getUserSync()?.name)
            val regimen = db.regimenDao().observeRegimen().first()
            assertEquals(25, regimen?.proteinBlockGrams)
            assertEquals(30, regimen?.carbBlockGrams)
            assertEquals(10, regimen?.fatBlockGrams)
            val training = db.regimenDao().observeDayTypes().first().single()
            assertEquals(DayType.TRAINING, training.id)
            assertEquals(
                listOf(7, 5, 2),
                listOf(training.proteinBlocks, training.carbBlocks, training.fatBlocks),
            )

            // The new nutrition tables can be written and read back.
            exerciseNutritionTables(db)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate5To6_keepsTheRegimen_andAddsAnEmptyLastMealTime() = runBlocking {
        createVersion(5) { db ->
            db.execSQL(
                "INSERT INTO regimen (id, proteinBlockGrams, carbBlockGrams, fatBlockGrams) " +
                    "VALUES (1, 20, 30, 10)"
            )
        }

        val db = openAppDatabase()
        try {
            val regimen = db.regimenDao().observeRegimen().first()
            assertEquals(20, regimen?.proteinBlockGrams)
            assertEquals(null, regimen?.lastMealMinutes)

            // The new column can be written and read back.
            db.regimenDao().upsertRegimen(regimen!!.copy(lastMealMinutes = 17 * 60 + 30))
            assertEquals(1050, db.regimenDao().observeRegimen().first()?.lastMealMinutes)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate6To7_keepsTheProfile_andAddsTheGoals() = runBlocking {
        createVersion(6) { db ->
            db.execSQL(
                "INSERT INTO user (id, name, goalSteps, goalCalories, goalActiveMinutes, weightUnit, " +
                    "lengthUnit, height, createdAt) VALUES (1, 'Ana', 12000, 500, 30, 'LBS', 'CM', 168.0, 0)"
            )
        }

        val db = openAppDatabase()
        try {
            val user = db.userDao().getUserSync()!!
            assertEquals("Ana", user.name)
            assertEquals(168.0, user.height!!, 0.0)
            assertEquals(12_000, user.goalSteps)
            assertEquals(WeightUnit.LBS, user.weightUnit)
            assertEquals(null, user.goalWeightKg)
            assertEquals(120, user.goalCardioMinutesWeekly)

            // The new columns can be written and read back.
            db.userDao().upsert(user.copy(goalWeightKg = 68.04, goalCardioMinutesWeekly = 150))
            val saved = db.userDao().getUserSync()!!
            assertEquals(68.04, saved.goalWeightKg!!, 0.0)
            assertEquals(150, saved.goalCardioMinutesWeekly)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate7To8_keepsTheProfile_andAddsTheGoalAnswers() = runBlocking {
        val today = LocalDate.of(2026, 12, 19)
        createVersion(7) { db ->
            db.execSQL(
                "INSERT INTO user (id, name, goalSteps, goalCalories, goalActiveMinutes, weightUnit, " +
                    "lengthUnit, height, createdAt, goalCardioMinutesWeekly) " +
                    "VALUES (1, 'Ana', 12000, 500, 30, 'KG', 'CM', 168.0, 0, 120)"
            )
            db.execSQL(
                "INSERT INTO daily_target (date, dayTypeId, proteinBlocks, carbBlocks, fatBlocks, " +
                    "proteinBlockGrams, carbBlockGrams, fatBlockGrams) " +
                    "VALUES (${today.toEpochDay()}, NULL, 4, 5, 5, 7, 9, 3)"
            )
        }

        val db = openAppDatabase()
        try {
            val user = db.userDao().getUserSync()!!
            assertEquals("Ana", user.name)
            assertEquals(168.0, user.height!!, 0.0)
            assertEquals(null, user.activityLevel)
            assertEquals(null, user.weightGoal)
            assertEquals(null, user.goalKcal)
            val target = db.dailyTargetDao().observeByDate(today).first()!!
            assertEquals(4, target.proteinBlocks)
            assertEquals(null, target.kcal)

            // The new columns can be written and read back.
            db.userDao().upsert(
                user.copy(
                    activityLevel = ActivityLevel.ON_FEET,
                    bodyFatPercent = 21.8,
                    weightGoal = WeightGoal.LOSE,
                    weightGoalPace = GoalPace.KG_0_5,
                    goalKcal = 2180,
                )
            )
            val saved = db.userDao().getUserSync()!!
            assertEquals(ActivityLevel.ON_FEET, saved.activityLevel)
            assertEquals(21.8, saved.bodyFatPercent!!, 0.0)
            assertEquals(WeightGoal.LOSE, saved.weightGoal)
            assertEquals(GoalPace.KG_0_5, saved.weightGoalPace)
            assertEquals(2180, saved.goalKcal)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate8To9_keepsLogs_andStoresTheirKcal() = runBlocking {
        createVersion(8) { db ->
            db.execSQL(
                "INSERT INTO food (id, name, kcalPer100g, proteinPer100g, carbPer100g, fatPer100g, " +
                    "source, isFavorite) VALUES (1, 'Skyr', 63.0, 11.0, 4.0, 0.2, 'CUSTOM', 0)"
            )
            db.execSQL(
                "INSERT INTO block_log (id, date, timestamp, proteinG, carbG, fatG, foodId, foodGrams, quickAdd) " +
                    "VALUES (1, 20437, 1, 16.5, 6.0, 0.3, 1, 150.0, 0)"
            )
            db.execSQL(
                "INSERT INTO block_log (id, date, timestamp, proteinG, carbG, fatG, foodId, foodGrams, quickAdd) " +
                    "VALUES (2, 20437, 2, 25.0, 15.0, 0.0, NULL, NULL, 1)"
            )
        }

        val db = openAppDatabase()
        try {
            val day = LocalDate.ofEpochDay(20437)
            val entries = db.blockLogDao().observeEntries(day).first()
            assertEquals(listOf(150.0, null), entries.map { it.foodGrams })
            assertEquals(listOf(16.5, 25.0), entries.map { it.proteinG })
            // Skyr: 63 kcal per 100 g × 150 g. Buttons: (25 × 4 + 15 × 4) × 1.15.
            assertEquals(94.5, entries[0].kcal, 1e-9)
            assertEquals(184.0, entries[1].kcal, 1e-9)
            assertEquals("Skyr", db.foodDao().getById(1)?.name)
            assertEquals(null, db.foodDao().getById(1)?.nameHr)
            assertEquals(278.5, db.blockLogDao().observeDayTotals(day).first().kcal, 1e-9)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate9To10_keepsFoods_andLinksBarcodesToThem() = runBlocking {
        createVersion(9) { db ->
            db.execSQL(
                "INSERT INTO food (id, name, kcalPer100g, proteinPer100g, carbPer100g, fatPer100g, " +
                    "source, isFavorite) VALUES (1, 'Chicken breast', 120.0, 22.5, 0.0, 2.6, 'USDA', 0)"
            )
        }

        val db = openAppDatabase()
        try {
            assertEquals(null, db.barcodeLinkDao().foodFor("3850999000010"))
            db.barcodeLinkDao().upsert(BarcodeLink("3850999000010", foodId = 1, createdAt = Instant.EPOCH))
            assertEquals("Chicken breast", db.barcodeLinkDao().foodFor("3850999000010")?.name)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate10To11_keepsTheRegimen_withNoChangeDated() = runBlocking {
        createVersion(10) { db ->
            db.execSQL(
                "INSERT INTO regimen (id, proteinBlockGrams, carbBlockGrams, fatBlockGrams, lastMealMinutes) " +
                    "VALUES (1, 20, 30, 10, 1050)"
            )
        }

        val db = openAppDatabase()
        try {
            val dao = db.regimenDao()
            assertEquals(Regimen(1, 20, 30, 10, 1050, targetsChangedOn = null), dao.getRegimen())
            // The first blocks aren't a change; other ones are dated.
            val today = LocalDate.of(2026, 12, 23)
            val rest = DayType(DayType.REST, null, 6, 6, 6, 2180, 150, 40, 1)
            dao.save(requireNotNull(dao.getRegimen()), listOf(rest), today)
            assertEquals(null, dao.getRegimen()?.targetsChangedOn)
            dao.save(requireNotNull(dao.getRegimen()), listOf(rest.copy(carbBlocks = 5)), today)
            assertEquals(today, dao.getRegimen()?.targetsChangedOn)
            dao.restore(requireNotNull(dao.getRegimen()).copy(targetsChangedOn = null), listOf(rest), today)
            assertEquals(null, dao.getRegimen()?.targetsChangedOn)
            assertEquals(6, dao.getDayType(DayType.REST)?.carbBlocks)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate11To12_keepsTheGoal_asPeaksEstimate() = runBlocking {
        createVersion(11) { db ->
            db.execSQL(
                "INSERT INTO user (id, name, goalSteps, goalCalories, goalActiveMinutes, goalCardioMinutesWeekly, " +
                    "weightUnit, lengthUnit, weightGoal, weightGoalPace, goalKcal, createdAt) " +
                    "VALUES (1, 'Ana', 10000, 500, 30, 120, 'KG', 'CM', 'LOSE', 'KG_0_5', 2180, 0)"
            )
        }

        val db = openAppDatabase()
        try {
            val user = db.userDao().getUserSync()
            assertEquals(2180, user?.goalKcal)
            assertEquals(false, user?.goalKcalIsOwn)
            db.userDao().update { it.copy(goalKcal = 1800, goalKcalIsOwn = true) }
            assertEquals(true, db.userDao().getUserSync()?.goalKcalIsOwn)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrate12To13_keepsSavedMeals_forBothDayTypes_withTheirFoodsKcal() = runBlocking {
        createVersion(12) { db ->
            db.execSQL(
                "INSERT INTO food (id, name, kcalPer100g, proteinPer100g, carbPer100g, fatPer100g, source, " +
                    "isFavorite) VALUES (7, 'Skyr', 60, 11, 4, 0.2, 'CUSTOM', 0)"
            )
            db.execSQL("INSERT INTO saved_meal (id, name, createdAt) VALUES (1, 'Breakfast', 0)")
            db.execSQL(
                "INSERT INTO saved_meal_item (mealId, position, foodId, foodGrams, proteinG, carbG, fatG) " +
                    "VALUES (1, 0, 7, 150, 16.5, 6, 0.3)"
            )
        }

        val db = openAppDatabase()
        try {
            val meal = db.savedMealDao().observeMealsWithItems().first().single()
            assertEquals("Breakfast", meal.meal.name)
            assertEquals(null, meal.meal.slot)
            assertEquals(listOf(true, true), listOf(meal.meal.onTraining, meal.meal.onRest))
            assertEquals(90.0, meal.items.single().item.kcal, 1e-9)
            assertEquals(16.5, meal.items.single().item.proteinG, 1e-9)
        } finally {
            db.close()
        }
    }

    private suspend fun exerciseNutritionTables(db: PeakDatabase) {
        val today = LocalDate.of(2026, 12, 10)
        db.foodDao().upsert(
            Food(
                name = "Skyr",
                kcalPer100g = 60.0,
                proteinPer100g = 11.0,
                carbPer100g = 0.0,
                fatPer100g = 0.5,
                source = FoodSource.CUSTOM,
            )
        )
        val foodId = db.foodDao().searchByName("Skyr").first().single().id
        db.blockLogDao().insert(
            BlockLog(
                date = today,
                timestamp = Instant.ofEpochMilli(1),
                proteinG = 16.5,
                carbG = 0.0,
                fatG = 0.0,
                foodId = foodId,
                foodGrams = 150.0,
            )
        )
        val mealId = db.savedMealDao().insertMealWithItems(
            SavedMeal(name = "Breakfast"),
            listOf(
                SavedMealItem(
                    mealId = 0, position = 0, foodId = foodId, foodGrams = 150.0,
                    proteinG = 16.5, carbG = 0.0, fatG = 0.0,
                ),
            ),
        )
        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.MONDAY, DayType.TRAINING))
        db.dailyTargetDao().insertIfAbsent(DailyTarget(today, DayType.TRAINING, 7, 5, 2, 25, 30, 10))

        assertEquals(16.5, db.blockLogDao().observeDayTotals(today).first().proteinG, 1e-9)
        assertNotNull(db.savedMealDao().observeMealsWithItems().first().single { it.meal.id == mealId })
        assertEquals(DayType.TRAINING, db.weekScheduleDao().observeAll().first().single().dayTypeId)
        assertEquals(7, db.dailyTargetDao().observeByDate(today).first()?.proteinBlocks)
    }

    private fun openAppDatabase(): PeakDatabase =
        Room.databaseBuilder(context, PeakDatabase::class.java, dbName)
            .addMigrations(*ALL_MIGRATIONS)
            .build()

    private fun createVersion(version: Int, seed: (SupportSQLiteDatabase) -> Unit) {
        val schema = instrumentation.context.assets
            .open("dev.tomislavmiksik.peak.core.data.local.PeakDatabase/$version.json")
            .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(version) {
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
