package dev.tomislavmiksik.peak.core.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tomislavmiksik.peak.core.data.local.dao.DayTotals
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Food
import dev.tomislavmiksik.peak.core.data.local.entity.FoodSource
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMeal
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMealItem
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

/**
 * The nutrition scenarios of the `nutrition` spec, against an in-memory database: today's
 * totals, grams surviving block-size changes, deleting a food, saved meals, the week schedule
 * and daily targets. There is no screen to drive yet, so these are instrumented tests, not
 * Maestro flows (TOM-98).
 */
@RunWith(AndroidJUnit4::class)
class NutritionDaoTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var db: PeakDatabase

    private val today = LocalDate.of(2026, 12, 10)
    private val yesterday = today.minusDays(1)

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(context, PeakDatabase::class.java).build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun food(
        name: String,
        proteinPer100g: Double = 20.0,
        carbPer100g: Double = 0.0,
        fatPer100g: Double = 5.0,
    ) = Food(
        name = name,
        kcalPer100g = 100.0,
        proteinPer100g = proteinPer100g,
        carbPer100g = carbPer100g,
        fatPer100g = fatPer100g,
        source = FoodSource.CUSTOM,
    )

    private suspend fun savedFood(food: Food): Long {
        db.foodDao().upsert(food)
        return db.foodDao().searchByName(food.name).first().single().id
    }

    private fun log(
        date: LocalDate,
        proteinG: Double,
        carbG: Double,
        fatG: Double,
        foodId: Long? = null,
        foodGrams: Double? = null,
        quickAdd: Boolean = foodId == null,
        timestamp: Long = 1L,
    ) = BlockLog(
        date = date,
        timestamp = Instant.ofEpochMilli(timestamp),
        proteinG = proteinG,
        carbG = carbG,
        fatG = fatG,
        foodId = foodId,
        foodGrams = foodGrams,
        quickAdd = quickAdd,
    )

    private val training = DayType(DayType.TRAINING, null, 7, 5, 2, 1700, 170, 75, 0)
    private val rest = DayType(DayType.REST, null, 5, 3, 2, null, null, null, 1)

    @Test
    fun todaysTotals_addUpFoodAndQuickAdds_andUpdateWhenOneIsRemoved() = runBlocking {
        // 150 g of a food with 20 g protein and 5 g fat per 100 g: 30 g protein, 7.5 g fat.
        val foodId = savedFood(food("Skyr"))
        db.blockLogDao().insert(log(today, 30.0, 0.0, 7.5, foodId = foodId, foodGrams = 150.0))
        db.blockLogDao().insert(log(today, 0.0, 60.0, 0.0, quickAdd = true, timestamp = 2L))
        // Yesterday's quick add doesn't count towards today.
        db.blockLogDao().insert(log(yesterday, 50.0, 0.0, 0.0, quickAdd = true, timestamp = 3L))

        assertEquals(DayTotals(30.0, 60.0, 7.5), db.blockLogDao().observeDayTotals(today).first())

        val quickAdd = db.blockLogDao().observeEntries(today).first().single { it.quickAdd }
        db.blockLogDao().delete(quickAdd)
        assertEquals(DayTotals(30.0, 0.0, 7.5), db.blockLogDao().observeDayTotals(today).first())
    }

    @Test
    fun aDayWithNothingLogged_totalsZero() = runBlocking {
        assertEquals(DayTotals(0.0, 0.0, 0.0), db.blockLogDao().observeDayTotals(today).first())
    }

    @Test
    fun changingBlockSizes_keepsLoggedGrams() = runBlocking {
        db.blockLogDao().insert(log(today, 50.0, 0.0, 0.0, quickAdd = true))

        db.regimenDao().save(
            Regimen(proteinBlockGrams = 20, carbBlockGrams = 30, fatBlockGrams = 10),
            listOf(training, rest),
            today,
        )

        val proteinG = db.blockLogDao().observeEntries(today).first().single().proteinG
        assertEquals(50.0, proteinG, 1e-9)
        // Shown with the stored (new) block size: 50 g / 20 g = 2.5 blocks.
        val blockGrams = db.regimenDao().observeRegimen().first()!!.proteinBlockGrams
        assertEquals(2.5, BlockCalculator.toBlocks(proteinG, blockGrams)!!, 1e-9)
    }

    @Test
    fun deletingAFood_keepsLoggedGrams_andRemovesItFromSavedMeals() = runBlocking {
        // 150 g of Skyr at 11 g protein per 100 g: 16.5 g protein.
        val foodId = savedFood(food("Skyr", proteinPer100g = 11.0))
        db.blockLogDao().insert(log(today, 16.5, 0.0, 0.0, foodId = foodId, foodGrams = 150.0))
        val mealId = db.savedMealDao().insertMealWithItems(
            SavedMeal(name = "Breakfast"),
            listOf(
                SavedMealItem(
                    mealId = 0, position = 0, foodId = foodId, foodGrams = 150.0,
                    proteinG = 16.5, carbG = 0.0, fatG = 0.0,
                ),
                SavedMealItem(mealId = 0, position = 1, proteinG = 0.0, carbG = 30.0, fatG = 0.0),
            ),
        )

        db.foodDao().delete(db.foodDao().getById(foodId)!!)

        val entry = db.blockLogDao().observeEntries(today).first().single()
        assertEquals(16.5, entry.proteinG, 1e-9)
        assertNull(entry.foodId)
        val meal = db.savedMealDao().observeMealsWithItems().first().single { it.meal.id == mealId }
        assertEquals(1, meal.items.size)
        assertEquals(30.0, meal.items.single().item.carbG, 1e-9)
    }

    @Test
    fun aSavedMeal_keepsItsItemsInOrder() = runBlocking {
        val oatsId = savedFood(food("Oats", proteinPer100g = 5.0, carbPer100g = 60.0, fatPer100g = 2.0))
        // The quick add is inserted first but has position 1.
        val mealId = db.savedMealDao().insertMealWithItems(
            SavedMeal(name = "Post-workout"),
            listOf(
                SavedMealItem(mealId = 0, position = 1, proteinG = 25.0, carbG = 0.0, fatG = 0.0),
                SavedMealItem(
                    mealId = 0, position = 0, foodId = oatsId, foodGrams = 80.0,
                    proteinG = 4.0, carbG = 48.0, fatG = 1.6,
                ),
            ),
        )

        val meal = db.savedMealDao().observeMealsWithItems().first().single { it.meal.id == mealId }

        assertEquals(listOf(0, 1), meal.items.map { it.item.position })
        assertEquals(oatsId, meal.items[0].item.foodId)
        assertEquals(80.0, meal.items[0].item.foodGrams!!, 1e-9)
        assertEquals(25.0, meal.items[1].item.proteinG, 1e-9)
        assertEquals("Oats", meal.items[0].food?.name)
        assertNull(meal.items[1].food)
    }

    @Test
    fun aChangedMeal_replacesItsItems_andDeletingItRemovesThem() = runBlocking {
        val dao = db.savedMealDao()
        val item = SavedMealItem(mealId = 0, position = 0, proteinG = 25.0, carbG = 0.0, fatG = 0.0, kcal = 115.0)
        val id = dao.insertMealWithItems(SavedMeal(name = "Shake"), listOf(item, item.copy(position = 1)))

        val saved = requireNotNull(dao.getMeal(id))
        dao.updateMealWithItems(saved.copy(name = "Whey", onRest = false), listOf(item.copy(kcal = 120.0)))

        val meal = dao.observeMealsWithItems().first().single()
        assertEquals("Whey", meal.meal.name)
        assertEquals(false, meal.meal.onRest)
        assertEquals(120.0, meal.items.single().item.kcal, 1e-9)

        dao.deleteById(id)
        assertEquals(0, dao.observeMealsWithItems().first().size)
    }

    @Test
    fun weekdaysMapToDayTypes_andDeletingADayType_unschedulesThem() = runBlocking {
        db.regimenDao().save(
            Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10),
            listOf(training, rest),
            today,
        )
        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.MONDAY, DayType.TRAINING))
        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.THURSDAY, DayType.TRAINING))
        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.SUNDAY, DayType.REST))

        suspend fun schedule() =
            db.weekScheduleDao().observeAll().first().associate { it.dayOfWeek to it.dayTypeId }
        assertEquals(
            mapOf(
                DayOfWeek.MONDAY to DayType.TRAINING,
                DayOfWeek.THURSDAY to DayType.TRAINING,
                DayOfWeek.SUNDAY to DayType.REST,
            ),
            schedule(),
        )

        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.MONDAY, DayType.REST))
        assertEquals(DayType.REST, schedule()[DayOfWeek.MONDAY])

        db.weekScheduleDao().clear(DayOfWeek.THURSDAY)
        assertNull(schedule()[DayOfWeek.THURSDAY])

        // Deleting the Training day type unschedules only its weekdays.
        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.THURSDAY, DayType.TRAINING))
        db.regimenDao().deleteDayTypes(listOf(training))
        assertNull(schedule()[DayOfWeek.THURSDAY])
        assertEquals(DayType.REST, schedule()[DayOfWeek.MONDAY])
        assertEquals(DayType.REST, schedule()[DayOfWeek.SUNDAY])
    }

    @Test
    fun deletingADayType_movesItsWeekdaysAndTodayToRest_andKeepsPastBlocks() = runBlocking {
        val refeed = DayType("refeed-1", "Refeed", 4, 8, 2, null, null, null, 2)
        db.regimenDao().save(
            Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10),
            listOf(training, rest, refeed),
            today,
        )
        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.MONDAY, DayType.TRAINING))
        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.SATURDAY, refeed.id))
        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.SUNDAY, refeed.id))
        val refeedTarget = DailyTarget(yesterday, refeed.id, 4, 8, 2, 25, 30, 10)
        db.dailyTargetDao().upsert(refeedTarget)
        db.dailyTargetDao().upsert(refeedTarget.copy(date = today))

        db.regimenDao().deleteDayType(refeed.id, today)

        val schedule = db.weekScheduleDao().observeAll().first().associate { it.dayOfWeek to it.dayTypeId }
        assertEquals(
            mapOf(
                DayOfWeek.MONDAY to DayType.TRAINING,
                DayOfWeek.SATURDAY to DayType.REST,
                DayOfWeek.SUNDAY to DayType.REST,
            ),
            schedule,
        )
        // Yesterday keeps 4 / 8 / 2 and loses only its day type; today takes Rest's blocks.
        assertEquals(refeedTarget.copy(dayTypeId = null), db.dailyTargetDao().observeByDate(yesterday).first())
        val todayTarget = db.dailyTargetDao().observeByDate(today).first()
        assertEquals(DayType.REST, todayTarget?.dayTypeId)
        assertEquals(rest.carbBlocks, todayTarget?.carbBlocks)
        assertNull(db.regimenDao().getDayType(refeed.id))
    }

    @Test
    fun savingBlockSizes_changesTodaysGramsOnly() = runBlocking {
        db.regimenDao().save(
            Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10),
            listOf(training, rest),
            today,
        )
        val target = DailyTarget(yesterday, DayType.TRAINING, 7, 5, 2, 25, 30, 10)
        db.dailyTargetDao().upsert(target)
        db.dailyTargetDao().upsert(target.copy(date = today))

        db.regimenDao().saveBlockSizes(Regimen(proteinBlockGrams = 20, carbBlockGrams = 30, fatBlockGrams = 10), today)

        assertEquals(target, db.dailyTargetDao().observeByDate(yesterday).first())
        assertEquals(
            target.copy(date = today, proteinBlockGrams = 20),
            db.dailyTargetDao().observeByDate(today).first(),
        )
    }

    @Test
    fun savingTheRegimenAgain_keepsTheWeekSchedule() = runBlocking {
        db.regimenDao().save(
            Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10),
            listOf(training, rest),
            today,
        )
        db.weekScheduleDao().set(WeekSchedule(DayOfWeek.MONDAY, DayType.TRAINING))

        // An UPSERT must not delete and re-insert the day type, or the CASCADE would wipe the schedule.
        db.regimenDao().save(
            Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10),
            listOf(training, rest),
            today,
        )

        val schedule = db.weekScheduleDao().observeAll().first()
        assertEquals(listOf(DayOfWeek.MONDAY), schedule.map { it.dayOfWeek })
    }

    @Test
    fun aRegimenSave_rewritesTodaysTarget_keepsYesterdays_andKeepsAMissingDay() = runBlocking {
        db.regimenDao().save(
            Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10),
            listOf(training, rest),
            today,
        )
        db.dailyTargetDao().insertIfAbsent(DailyTarget(today, DayType.TRAINING, 7, 5, 2, 25, 30, 10))
        db.dailyTargetDao().insertIfAbsent(DailyTarget(yesterday, DayType.TRAINING, 7, 5, 2, 25, 30, 10))
        // insertIfAbsent never overwrites an existing day.
        db.dailyTargetDao().insertIfAbsent(DailyTarget(today, DayType.REST, 9, 9, 9, 1, 1, 1))

        db.regimenDao().save(
            Regimen(proteinBlockGrams = 20, carbBlockGrams = 30, fatBlockGrams = 10),
            listOf(training.copy(proteinBlocks = 8, carbBlocks = 6), rest),
            today,
        )

        assertEquals(
            DailyTarget(yesterday, DayType.TRAINING, 7, 5, 2, 25, 30, 10),
            db.dailyTargetDao().observeByDate(yesterday).first(),
        )
        // Today's target also takes the day type's saved kcal (TOM-121).
        assertEquals(
            DailyTarget(today, DayType.TRAINING, 8, 6, 2, 20, 30, 10, kcal = 1700),
            db.dailyTargetDao().observeByDate(today).first(),
        )
    }

    @Test
    fun theButtonEntry_isTheDaysQuickAddWithoutFood_andCanBeUpdated() = runBlocking {
        val skyr = savedFood(food("Skyr"))
        val dao = db.blockLogDao()
        fun log(date: LocalDate, proteinG: Double, carbG: Double = 0.0) =
            BlockLog(date = date, timestamp = Instant.EPOCH, proteinG = proteinG, carbG = carbG, fatG = 0.0)
        dao.insert(log(today, proteinG = 30.0).copy(foodId = skyr, foodGrams = 150.0))
        dao.insert(log(yesterday, proteinG = 25.0).copy(quickAdd = true))
        assertNull(dao.findButtonEntry(today))

        dao.insert(log(today, proteinG = 25.0, carbG = 15.0).copy(quickAdd = true))
        val entry = requireNotNull(dao.findButtonEntry(today))
        assertEquals(25.0, entry.proteinG, 0.0)

        dao.update(entry.copy(proteinG = 12.5))
        assertEquals(12.5, requireNotNull(dao.findButtonEntry(today)).proteinG, 0.0)
        assertEquals(DayTotals(42.5, 15.0, 0.0), dao.observeDayTotals(today).first())
    }

    @Test
    fun targetsInARange_skipMissingDays() = runBlocking {
        db.regimenDao().save(
            Regimen(proteinBlockGrams = 25, carbBlockGrams = 30, fatBlockGrams = 10),
            listOf(training, rest),
            today,
        )
        val dao = db.dailyTargetDao()
        dao.insertIfAbsent(DailyTarget(today.minusDays(3), DayType.TRAINING, 7, 5, 2, 25, 30, 10))
        dao.insertIfAbsent(DailyTarget(yesterday, DayType.REST, 6, 4, 3, 25, 30, 10))
        dao.insertIfAbsent(DailyTarget(today.plusDays(1), DayType.REST, 6, 4, 3, 25, 30, 10))

        val range = dao.observeRange(today.minusDays(3), today).first()

        assertEquals(listOf(today.minusDays(3), yesterday), range.map { it.date })
    }
}
