package dev.tomislavmiksik.peak.core.data.nutrition

import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.core.domain.model.NutritionDay
import dev.tomislavmiksik.peak.testing.FakeNutritionDb
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class NutritionRepositoryImplTest {

    private val db = FakeNutritionDb()

    // Monday 2026-12-07, midday UTC: a Training day by the default plan.
    private val clock = MutableClock(Instant.parse("2026-12-07T12:00:00Z"))
    private val repository = NutritionRepositoryImpl(
        db.blockLogDao, db.foodDao, db.dailyTargetDao, db.regimenDao, db.weekScheduleDao, db.transactor, clock,
    )
    private val monday = LocalDate.of(2026, 12, 7)

    private suspend fun today(): NutritionDay = repository.today.first()

    @Test
    fun `the first read of a day stores its target from the plan`() = runTest {
        db.onboarded()

        val day = today()

        assertEquals(DayType.TRAINING, day.dayTypeId)
        assertEquals(listOf(4, 5, 5), Macro.entries.map { requireNotNull(day.targets)[it] })
        assertEquals(DayType.TRAINING, db.targets.value.getValue(monday).dayTypeId)
        assertEquals(MacroGrams.ZERO, day.eaten)
        assertNull(day.buttons)
    }

    @Test
    fun `without saved day types there is no target`() = runTest {
        val day = today()
        assertNull(day.targets)
        assertEquals(emptyMap<LocalDate, Any>(), db.targets.value)
    }

    @Test
    fun `buttons add grams to one entry, and undo puts it back`() = runTest {
        db.onboarded()
        today()

        val firstUndo = repository.adjustButtons(monday, Macro.Protein, 1.0)
        repository.adjustButtons(monday, Macro.Carb, 0.5)

        val day = today()
        assertEquals(MacroGrams(protein = 25.0, carb = 15.0), day.eaten)
        assertEquals(MacroGrams(protein = 25.0, carb = 15.0), day.buttons?.grams)
        assertEquals(1, db.logs.value.size)
        assertNull(requireNotNull(firstUndo).previous)

        val undoCarbs = requireNotNull(repository.adjustButtons(monday, Macro.Carb, -0.5))
        repository.undo(undoCarbs)
        assertEquals(MacroGrams(protein = 25.0, carb = 15.0), today().eaten)

        repository.undo(firstUndo)
        assertEquals(MacroGrams.ZERO, today().eaten)
        assertEquals(0, db.logs.value.size)
    }

    @Test
    fun `minus stops at zero and removes the entry when it's empty`() = runTest {
        db.onboarded()
        today()
        repository.adjustButtons(monday, Macro.Protein, 1.0)

        repository.adjustButtons(monday, Macro.Protein, -0.5)
        assertEquals(12.5, today().eaten.protein, 0.0)
        repository.adjustButtons(monday, Macro.Protein, -0.5)
        assertEquals(0, db.logs.value.size)

        assertNull(repository.adjustButtons(monday, Macro.Protein, -0.5))
        assertEquals(0, db.logs.value.size)
    }

    @Test
    fun `switching the day type changes the targets and keeps the logs`() = runTest {
        db.onboarded()
        today()
        repository.adjustButtons(monday, Macro.Protein, 1.0)

        repository.setDayType(monday, DayType.REST)

        val day = today()
        assertEquals(DayType.REST, day.dayTypeId)
        assertEquals(listOf(4, 4, 4), Macro.entries.map { requireNotNull(day.targets)[it] })
        assertEquals(25.0, day.eaten.protein, 0.0)
    }

    @Test
    fun `a missed training moves to today with a notice, until today is switched`() = runTest {
        db.onboarded()
        db.schedule.value = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
            .map { WeekSchedule(it, DayType.TRAINING) }
        // Tuesday; Monday was never opened, though the app was in use the week before.
        db.targets.value = mapOf(monday.minusDays(1) to rest(monday.minusDays(1)))
        clock.now = Instant.parse("2026-12-08T09:00:00Z")
        val tuesday = monday.plusDays(1)

        val day = today()
        assertEquals(DayType.TRAINING, day.dayTypeId)
        assertEquals(DayOfWeek.MONDAY, day.movedFrom)

        repository.setDayType(tuesday, DayType.REST)
        assertNull(today().movedFrom)
    }

    @Test
    fun `a new day starts at zero at midnight and the previous day keeps its grams`() = runTest {
        db.onboarded()
        clock.now = Instant.parse("2026-12-07T23:50:00Z")
        val days = collectDays()
        repository.adjustButtons(monday, Macro.Protein, 2.0)
        runCurrent()
        assertEquals(50.0, days.last().eaten.protein, 0.0)

        clock.now = Instant.parse("2026-12-08T00:00:01Z")
        advanceTimeBy(10 * 60 * 1000L + 1)

        assertEquals(monday.plusDays(1), days.last().date)
        assertEquals(0.0, days.last().eaten.protein, 0.0)
        assertEquals(50.0, db.logs.value.single().proteinG, 0.0)
        assertEquals(monday, db.logs.value.single().date)
    }

    private fun TestScope.collectDays(): List<NutritionDay> {
        val days = mutableListOf<NutritionDay>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repository.today.collect { days += it } }
        return days
    }

    private fun rest(date: LocalDate) = DailyTarget(date, DayType.REST, 4, 4, 4, 25, 30, 10)

    @Test
    fun `a fresh install doesn't owe trainings from before it was installed`() = runTest {
        db.onboarded()
        // Friday of the same week, nothing stored yet.
        clock.now = Instant.parse("2026-12-11T09:00:00Z")

        val day = today()

        assertEquals(DayType.TRAINING, day.dayTypeId)
        assertNull(day.movedFrom)
    }

    @Test
    fun `a past day without a target shows the plan's and stores nothing until something is logged`() = runTest {
        db.onboarded()
        today()
        // Last Monday: a Training day by the default plan, never opened.
        val lastMonday = monday.minusWeeks(1)

        val day = repository.day(lastMonday).first()

        assertEquals(DayType.TRAINING, day.dayTypeId)
        assertEquals(listOf(4, 5, 5), Macro.entries.map { requireNotNull(day.targets)[it] })
        assertNull(db.targets.value[lastMonday])

        repository.adjustButtons(lastMonday, Macro.Protein, 1.0)

        assertEquals(DayType.TRAINING, db.targets.value.getValue(lastMonday).dayTypeId)
        assertEquals(25, db.targets.value.getValue(lastMonday).proteinBlockGrams)
        assertEquals(25.0, repository.day(lastMonday).first().eaten.protein, 0.0)
        assertEquals(0.0, today().eaten.protein, 0.0)
    }

    @Test
    fun `adding a food to a past day stores its target and logs it there`() = runTest {
        db.onboarded()
        val yesterday = monday.minusDays(1)

        repository.addFood(yesterday, chicken, 100.0)

        assertEquals(yesterday, db.logs.value.single().date)
        // Sunday: a Training day by the default plan.
        assertEquals(DayType.TRAINING, db.targets.value.getValue(yesterday).dayTypeId)
        assertEquals(1, repository.day(yesterday).first().foods.size)
    }

    @Test
    fun `logged dates are the days with any entry`() = runTest {
        db.onboarded()
        repository.adjustButtons(monday, Macro.Protein, 1.0)
        repository.addFood(monday.minusDays(2), chicken, 100.0)

        assertEquals(setOf(monday, monday.minusDays(2)), repository.loggedDates.first())
    }

    @Test
    fun `logged kcal is summed per date, without the days outside or without an entry`() = runTest {
        db.onboarded()
        repository.addFood(monday.minusDays(1), chicken, 100.0)
        repository.addFood(monday.minusDays(1), chicken, 200.0)
        // One protein block: 25 g × 4 kcal and the hidden 15 %.
        repository.adjustButtons(monday.minusDays(3), Macro.Protein, 1.0)
        repository.addFood(monday, chicken, 100.0)
        repository.addFood(monday.minusDays(4), chicken, 100.0)

        val logged = repository.loggedKcal(monday.minusDays(3), monday.minusDays(1))

        assertEquals(setOf(monday.minusDays(3), monday.minusDays(1)), logged.keys)
        assertEquals(360.0, logged.getValue(monday.minusDays(1)), 1e-9)
        assertEquals(115.0, logged.getValue(monday.minusDays(3)), 1e-9)
    }

    @Test
    fun `logging a meal adds each food with the values the meal keeps, and Undo removes only those`() = runTest {
        db.onboarded()
        repository.adjustButtons(monday, Macro.Protein, 1.0)
        val other = repository.addFood(monday, chicken, 100.0)
        // Saved at 100 kcal, whatever the food's values are now.
        val old = MealItem(chicken, 80.0, 100.0, MacroGrams(protein = 20.0))
        val meal = Meal(id = 1, name = "Lunch", items = listOf(MealItem.of(chicken, 200.0), old))

        val undo = requireNotNull(repository.logMeal(monday, meal))

        val day = today()
        assertEquals(listOf(100.0, 200.0, 80.0), day.foods.map { it.grams })
        assertEquals(listOf(120.0, 240.0, 100.0), day.foods.map { it.kcal })
        assertEquals(20.0, day.foods.last().macros.protein, 0.0)
        assertEquals(340.0, undo.kcal, 1e-9)
        assertEquals(25, undo.sizes.proteinGrams)

        // One of them removed by hand first.
        repository.removeFood(undo.entryIds.first())
        repository.undoLogMeal(undo)

        assertEquals(listOf(other.entryId), today().foods.map { it.entryId })
        assertEquals(25.0, requireNotNull(today().buttons).grams.protein, 0.0)
    }

    @Test
    fun `logging a meal on a past day stores its target, and a meal without foods logs nothing`() = runTest {
        db.onboarded()
        val yesterday = monday.minusDays(1)

        assertNull(repository.logMeal(yesterday, Meal(name = "Empty")))
        assertNull(db.targets.value[yesterday])

        repository.logMeal(yesterday, Meal(name = "Lunch", items = listOf(MealItem.of(chicken, 100.0))))

        assertEquals(yesterday, db.logs.value.single().date)
        assertEquals(DayType.TRAINING, db.targets.value.getValue(yesterday).dayTypeId)
    }

    private fun importRow(food: String?, kcal: Double, protein: Double, hour: Int = 12) =
        dev.tomislavmiksik.peak.core.domain.model.FoodLogRow(
            java.time.LocalTime.of(hour, 0),
            food,
            food?.let { 250.0 },
            kcal,
            MacroGrams(protein, 10.0, 5.0),
        )

    private fun importPlan(
        replace: Boolean,
        vararg days: Pair<LocalDate, List<dev.tomislavmiksik.peak.core.domain.model.FoodLogRow>>,
    ) =
        dev.tomislavmiksik.peak.core.domain.model.FoodLogImportPlan(sortedMapOf(*days), replace, 0, 0)

    @Test
    fun `a food log import links known foods and adds the rest up into the day's quick add`() = runTest {
        db.onboarded()
        val rows = listOf(
            importRow("Chicken", 300.0, 56.0, hour = 8),
            importRow("Grandma's soup", 200.0, 10.0, hour = 13),
            importRow(null, 450.0, 30.0, hour = 19),
        )

        repository.importFoodLog(importPlan(false, monday to rows), mapOf("Chicken" to 7L))

        val logs = db.logs.value
        assertEquals(2, logs.size)
        val food = logs.single { it.foodId == 7L }
        assertEquals(250.0, food.foodGrams)
        assertEquals(300.0, food.kcal, 0.0)
        assertEquals(Instant.parse("2026-12-07T08:00:00Z"), food.timestamp)
        val quick = logs.single { it.quickAdd }
        assertEquals(650.0, quick.kcal, 0.0)
        assertEquals(40.0, quick.proteinG, 0.0)
        assertEquals(Instant.parse("2026-12-07T19:00:00Z"), quick.timestamp)
        // The day's target is stored, as logging does.
        assertEquals(DayType.TRAINING, db.targets.value.getValue(monday).dayTypeId)
        assertEquals(950.0, today().eatenKcal, 0.0)
    }

    @Test
    fun `Overwrite replaces the day's whole food log`() = runTest {
        db.onboarded()
        repository.adjustButtons(monday, Macro.Protein, 1.0)
        repository.addFood(monday, chicken, 100.0)

        repository.importFoodLog(importPlan(true, monday to listOf(importRow(null, 450.0, 30.0))), emptyMap())

        val quick = db.logs.value.single()
        assertEquals(450.0, quick.kcal, 0.0)
        assertEquals(30.0, quick.proteinG, 0.0)
    }

    private val chicken = dev.tomislavmiksik.peak.core.domain.model.FoodItem(
        id = 7,
        name = "Chicken",
        nameHr = null,
        kcalPer100g = 120.0,
        per100g = MacroGrams(protein = 22.5, carb = 0.0, fat = 2.6),
        origin = dev.tomislavmiksik.peak.core.domain.model.FoodOrigin.Custom,
    )
}
