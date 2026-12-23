package dev.tomislavmiksik.peak.ui.nutrition

import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.ui.food.AddedFoodNotices
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import dev.tomislavmiksik.peak.core.data.meals.SavedMealRepositoryImpl
import dev.tomislavmiksik.peak.core.data.nutrition.NutritionRepositoryImpl
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.NutritionDay
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.testing.FakeNutritionDb
import dev.tomislavmiksik.peak.ui.meals.MealNotices
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.testing.MutableClock
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalTime
import dev.tomislavmiksik.peak.core.data.regimen.RegimenRepositoryImpl
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

/** Nutrition today's ViewModel over the real repository and in-memory tables (change 0006). */
@OptIn(ExperimentalCoroutinesApi::class)
class NutritionTodayViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val db = FakeNutritionDb().apply { onboarded() }

    // Monday 2026-12-07: Training by the default plan.
    private val clock = MutableClock(Instant.parse("2026-12-07T12:00:00Z"))
    private val repository = NutritionRepositoryImpl(
        db.blockLogDao, db.foodDao, db.dailyTargetDao, db.regimenDao, db.weekScheduleDao, db.transactor, clock,
    )
    private val regimenRepository = RegimenRepositoryImpl(db.regimenDao, db.weekScheduleDao, clock)
    private val savedMeals = SavedMealRepositoryImpl(db.savedMealDao, db.foodDao, db.transactor, clock)
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())
    private val mealNotices = MealNotices()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val viewModels = mutableListOf<NutritionViewModel>()

    /**
     * runTest waits for every coroutine to finish, and the ViewModel keeps today's midnight timer
     * running for as long as it lives: cancel it when the test body is done, as clearing it would.
     */
    private fun vmTest(body: suspend TestScope.() -> Unit): TestResult = runTest(dispatcher) {
        try {
            body()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.createViewModel(): Pair<NutritionViewModel, List<NutritionEvent>> {
        val viewModel = NutritionViewModel(
            repository, regimenRepository, savedMeals, preferences, clock, AddedFoodNotices(), mealNotices,
        )
            .also { viewModels += it }
        val events = mutableListOf<NutritionEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.eventFlow.collect { events += it }
        }
        runCurrent()
        return viewModel to events
    }

    private val NutritionViewModel.loaded: NutritionContent.Loaded
        get() = stateFlow.value.content as NutritionContent.Loaded

    private fun NutritionContent.Loaded.row(macro: Macro) = rows.single { it.macro == macro }

    private val chicken = FoodItem(
        id = 2646170,
        name = "Chicken, breast, boneless, skinless, raw",
        nameHr = "Pileća prsa, bez kosti i kože, sirova",
        origin = FoodOrigin.Usda,
        kcalPer100g = 112.0,
        per100g = MacroGrams(protein = 22.5, carb = 0.0, fat = 1.93),
    )

    @Test
    fun `an added food counts its blocks and stored kcal, and Undo takes it back`() = vmTest {
        val notices = AddedFoodNotices()
        val viewModel = NutritionViewModel(
            repository, regimenRepository, savedMeals, preferences, clock, notices, mealNotices,
        )
            .also { viewModels += it }
        val events = mutableListOf<NutritionEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        runCurrent()
        viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, 1.0))
        runCurrent()

        val undo = repository.addFood(LocalDate.of(2026, 12, 7), chicken, 222.0)
        notices.post(undo)
        runCurrent()

        val day = viewModel.loaded
        assertEquals(3.0, day.row(Macro.Protein).eaten, 0.01)
        assertEquals(0.428, day.row(Macro.Fat).eaten, 1e-3)
        // Buttons 115 kcal (25 g protein) + chicken 248.64 kcal.
        assertEquals(364, day.eatenKcal)
        val row = day.foods.single()
        assertEquals("Chicken, breast, boneless, skinless, raw", row.name)
        assertEquals("Pileća prsa, bez kosti i kože, sirova", row.displayName(croatian = true))
        assertEquals(222.0, row.grams, 0.0)
        assertEquals(2.0, row.blocks.getValue(Macro.Protein), 0.01)
        assertEquals(NutritionEvent.ShowFoodAdded(undo), events.last())
        assertNull(notices.pending.value)

        viewModel.trySendAction(NutritionAction.UndoAddFood(undo))
        runCurrent()
        assertEquals(1.0, viewModel.loaded.row(Macro.Protein).eaten, 1e-9)
        assertEquals(115, viewModel.loaded.eatenKcal)
        assertTrue(viewModel.loaded.foods.isEmpty())
        // The food stays in Peak's own table for next time.
        assertEquals(1, db.foods.value.size)
    }

    @Test
    fun `a meal logged on Saved meals shows once with Undo, which removes only its foods`() = vmTest {
        val (viewModel, events) = createViewModel()
        val date = LocalDate.of(2026, 12, 7)
        repository.addFood(date, chicken, 222.0)
        val undo = requireNotNull(
            repository.logMeal(date, Meal(name = "Lunch", items = List(2) { MealItem.of(chicken, 100.0) })),
        )
        mealNotices.postLogged(undo)
        runCurrent()
        assertEquals(NutritionEvent.ShowMealLogged(undo), events.last())
        assertNull(mealNotices.logged.value)
        assertEquals(3, viewModel.loaded.foods.size)

        viewModel.trySendAction(NutritionAction.UndoLogMeal(undo))
        runCurrent()
        assertEquals(222.0, viewModel.loaded.foods.single().grams, 0.0)
    }

    @Test
    fun `Quick log shows the meals for the day's type and logs one to the day on screen`() = vmTest {
        val items = listOf(MealItem.of(chicken, 100.0))
        savedMeals.save(Meal(name = "Both", items = items))
        savedMeals.save(Meal(name = "Rest", onTraining = false, items = items))
        val (viewModel, events) = createViewModel()
        fun names() = viewModel.stateFlow.value.quickMeals?.map { it.name }
        // Saturday: Rest by the default plan is set by hand here, so the test doesn't lean on it.
        val saturday = LocalDate.of(2026, 12, 5)
        repository.setDayType(saturday, DayType.REST)
        assertEquals(listOf("Both"), names())

        viewModel.trySendAction(NutritionAction.SelectDate(saturday))
        runCurrent()
        assertEquals(listOf("Both", "Rest"), names())
        viewModel.trySendAction(NutritionAction.LogMeal(requireNotNull(viewModel.stateFlow.value.quickMeals).last()))
        runCurrent()

        assertEquals(saturday, db.logs.value.single().date)
        assertEquals("Rest", (events.last() as NutritionEvent.ShowMealLogged).undo.name)
    }

    @Test
    fun `All meals opens Saved meals for the day on screen`() = vmTest {
        val (viewModel, events) = createViewModel()
        viewModel.trySendAction(NutritionAction.AllMealsClick)
        viewModel.trySendAction(NutritionAction.SelectDate(LocalDate.of(2026, 12, 5)))
        viewModel.trySendAction(NutritionAction.AllMealsClick)
        runCurrent()
        assertEquals(
            listOf(NutritionEvent.OpenSavedMeals(null), NutritionEvent.OpenSavedMeals(LocalDate.of(2026, 12, 5))),
            events,
        )
    }

    @Test
    fun `Remove takes a food off today, and Undo brings it back with the same values`() = vmTest {
        val (viewModel, events) = createViewModel()
        val added = repository.addFood(LocalDate.of(2026, 12, 7), chicken, 222.0)
        runCurrent()
        assertEquals(249, viewModel.loaded.eatenKcal)

        viewModel.trySendAction(NutritionAction.RemoveFood(added.entryId))
        runCurrent()
        assertEquals(0, viewModel.loaded.eatenKcal)
        assertEquals(0.0, viewModel.loaded.row(Macro.Protein).eaten, 0.0)
        assertTrue(viewModel.loaded.foods.isEmpty())
        val removed = (events.last() as NutritionEvent.ShowFoodRemoved).undo
        assertEquals("Chicken, breast, boneless, skinless, raw", removed.name)

        viewModel.trySendAction(NutritionAction.UndoRemoveFood(removed))
        runCurrent()
        assertEquals(249, viewModel.loaded.eatenKcal)
        assertEquals(2.0, viewModel.loaded.row(Macro.Protein).eaten, 0.01)
        assertEquals(listOf(added.entryId), viewModel.loaded.foods.map { it.entryId })
        assertEquals(222.0, viewModel.loaded.foods.single().grams, 0.0)
    }

    @Test
    fun `logging the same built-in food twice copies it once`() = vmTest {
        val (viewModel, _) = createViewModel()
        repository.addFood(LocalDate.of(2026, 12, 7), chicken, 100.0)
        repository.addFood(LocalDate.of(2026, 12, 7), chicken, 200.0)
        runCurrent()

        assertEquals(1, db.foods.value.size)
        assertEquals("2646170", db.foods.value.single().fdcId)
        assertEquals(listOf(100.0, 200.0), viewModel.loaded.foods.map { it.grams })
        // 112 + 224 kcal; protein 22.5 + 45 g.
        assertEquals(336, viewModel.loaded.eatenKcal)
        assertEquals(67.5, viewModel.loaded.proteinGrams, 1e-9)
    }

    @Test
    fun `a day with nothing logged shows zero against the target`() = vmTest {
        val (viewModel, _) = createViewModel()

        val day = viewModel.loaded
        assertEquals(DayKind.Training, day.dayKind)
        assertEquals(listOf(4, 5, 5), day.rows.map { it.target })
        assertEquals(listOf(0.0, 0.0, 0.0), day.rows.map { it.eaten })
        assertEquals(0, day.eatenKcal)
        assertEquals(1670, day.targetKcal)
        assertNull(day.logged)
        day.rows.forEach { assertFalse(it.canRemove) }
    }

    @Test
    fun `plus one and plus a half add blocks, the estimate and one logged entry`() = vmTest {
        val (viewModel, events) = createViewModel()

        viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, 1.0))
        runCurrent()
        viewModel.trySendAction(NutritionAction.Adjust(Macro.Carb, 0.5))
        runCurrent()

        val day = viewModel.loaded
        assertEquals(1.0, day.row(Macro.Protein).eaten, 0.0)
        assertEquals(0.5, day.row(Macro.Carb).eaten, 0.0)
        assertEquals(184, day.eatenKcal)
        assertEquals(25.0, day.proteinGrams, 0.0)
        assertEquals(mapOf(Macro.Protein to 1.0, Macro.Carb to 0.5, Macro.Fat to 0.0), day.logged?.blocks)
        assertTrue(day.row(Macro.Protein).canRemove)
        assertFalse(day.row(Macro.Fat).canRemove)
        assertEquals(
            listOf(Macro.Protein to 1.0, Macro.Carb to 0.5),
            events.filterIsInstance<NutritionEvent.ShowLogged>().map { it.macro to it.blocks },
        )
    }

    @Test
    fun `in Calories and macros the rows carry grams against target grams`() = vmTest {
        preferences.setTracking(NutritionTracking.Macros)
        val (viewModel, events) = createViewModel()
        assertEquals(NutritionTracking.Macros, viewModel.stateFlow.value.tracking)
        assertEquals(listOf(100, 150, 50), viewModel.loaded.rows.map { it.targetGrams })

        viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, 1.0))
        runCurrent()
        viewModel.trySendAction(NutritionAction.Adjust(Macro.Carb, 0.5))
        runCurrent()

        val day = viewModel.loaded
        assertEquals(listOf(25.0, 15.0, 0.0), day.rows.map { it.eatenGrams })
        assertEquals(184, day.eatenKcal)
        assertEquals(1670, day.targetKcal)
        // Calories and macros counts down from the day type's saved kcal, not the blocks' (TOM-124).
        assertEquals(1700, day.macrosTargetKcal)
        assertEquals(mapOf(Macro.Protein to 25.0, Macro.Carb to 15.0, Macro.Fat to 0.0), day.logged?.grams)
        assertEquals(
            listOf(25.0, 15.0),
            events.filterIsInstance<NutritionEvent.ShowLogged>().map { it.grams },
        )

        // Switching back shows the same log in blocks.
        preferences.setTracking(NutritionTracking.Blocks)
        runCurrent()
        assertEquals(NutritionTracking.Blocks, viewModel.stateFlow.value.tracking)
        assertEquals(listOf(1.0, 0.5, 0.0), viewModel.loaded.rows.map { it.eaten })
    }

    @Test
    fun `undo takes back the tap its snackbar named`() = vmTest {
        val (viewModel, events) = createViewModel()
        repeat(2) {
            viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, 1.0))
            runCurrent()
        }
        viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, -0.5))
        runCurrent()
        assertEquals(1.5, viewModel.loaded.row(Macro.Protein).eaten, 0.0)

        val removed = events.filterIsInstance<NutritionEvent.ShowLogged>().last()
        assertEquals(-0.5, removed.blocks, 0.0)
        viewModel.trySendAction(NutritionAction.Undo(removed.undo))
        runCurrent()

        assertEquals(2.0, viewModel.loaded.row(Macro.Protein).eaten, 0.0)
    }

    @Test
    fun `minus at zero changes nothing and shows no snackbar`() = vmTest {
        val (viewModel, events) = createViewModel()
        viewModel.trySendAction(NutritionAction.Adjust(Macro.Fat, -0.5))
        runCurrent()
        assertTrue(events.isEmpty())
    }

    @Test
    fun `a failed write shows an error and keeps the counts`() = vmTest {
        val (viewModel, events) = createViewModel()
        db.failWrites = true

        viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, 1.0))
        runCurrent()

        assertEquals(listOf<NutritionEvent>(NutritionEvent.ShowWriteFailed), events)
        assertEquals(0.0, viewModel.loaded.row(Macro.Protein).eaten, 0.0)
    }

    @Test
    fun `the chip switches today to Rest and back, keeping the logs`() = vmTest {
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, 1.0))
        runCurrent()

        viewModel.trySendAction(NutritionAction.DayChipClick)
        runCurrent()
        assertTrue(viewModel.stateFlow.value.isPickingDayType)
        assertEquals(listOf("training", "rest"), viewModel.stateFlow.value.dayTypes.map { it.id })
        viewModel.trySendAction(NutritionAction.PickDayType(DayType.REST))
        runCurrent()
        assertFalse(viewModel.stateFlow.value.isPickingDayType)
        assertEquals(DayKind.Rest, viewModel.loaded.dayKind)
        assertEquals(listOf(4, 4, 4), viewModel.loaded.rows.map { it.target })
        assertEquals(1430, viewModel.loaded.targetKcal)
        assertEquals(115, viewModel.loaded.eatenKcal)
        assertEquals(1.0, viewModel.loaded.row(Macro.Protein).eaten, 0.0)

        viewModel.trySendAction(NutritionAction.DayChipClick)
        viewModel.trySendAction(NutritionAction.PickDayType(DayType.TRAINING))
        runCurrent()
        assertEquals(DayKind.Training, viewModel.loaded.dayKind)
        assertEquals(5, viewModel.loaded.row(Macro.Carb).target)
    }

    @Test
    fun `a moved training is explained, until the chip switches it`() = vmTest {
        db.schedule.value = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
            .map { WeekSchedule(it, DayType.TRAINING) }
        // Tuesday; Monday missed, and the app was in use the Sunday before.
        val sunday = LocalDate.of(2026, 12, 6)
        db.targets.value = mapOf(sunday to DailyTarget(sunday, DayType.REST, 4, 4, 4, 25, 30, 10))
        clock.now = Instant.parse("2026-12-08T09:00:00Z")
        val (viewModel, _) = createViewModel()

        assertEquals(DayKind.Training, viewModel.loaded.dayKind)
        assertEquals(DayOfWeek.MONDAY, viewModel.loaded.movedFrom)

        viewModel.trySendAction(NutritionAction.DayChipClick)
        viewModel.trySendAction(NutritionAction.PickDayType(DayType.REST))
        runCurrent()
        assertEquals(DayKind.Rest, viewModel.loaded.dayKind)
        assertNull(viewModel.loaded.movedFrom)
    }

    @Test
    fun `a new day starts at zero`() = vmTest {
        clock.now = Instant.parse("2026-12-07T23:50:00Z")
        val (viewModel, _) = createViewModel()
        repeat(2) {
            viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, 1.0))
            runCurrent()
        }
        assertEquals(2.0, viewModel.loaded.row(Macro.Protein).eaten, 0.0)

        clock.now = Instant.parse("2026-12-08T00:00:01Z")
        advanceTimeBy(10 * 60 * 1000L + 1)
        runCurrent()

        assertEquals(LocalDate.of(2026, 12, 8), viewModel.stateFlow.value.date)
        assertEquals(0.0, viewModel.loaded.row(Macro.Protein).eaten, 0.0)
        assertEquals(50.0, db.logs.value.single { it.date == LocalDate.of(2026, 12, 7) }.proteinG, 0.0)
    }

    @Test
    fun `a failed read shows an error, and retry loads again`() = vmTest {
        val failing = MutableStateFlow(true)
        val viewModel = NutritionViewModel(
            object : NutritionRepository by repository {
                override val today: Flow<NutritionDay> = flow {
                    if (failing.value) throw android.database.sqlite.SQLiteException("disk I/O error")
                    emitAll(repository.today)
                }
            },
            regimenRepository,
            savedMeals,
            preferences,
            clock,
            AddedFoodNotices(),
            mealNotices,
        ).also { viewModels += it }
        runCurrent()
        assertEquals(NutritionContent.Error, viewModel.stateFlow.value.content)

        failing.value = false
        viewModel.trySendAction(NutritionAction.Retry)
        runCurrent()
        assertEquals(DayKind.Training, viewModel.loaded.dayKind)
    }

    @Test
    fun `without saved day types there is no target`() = vmTest {
        db.dayTypes.value = emptyList()
        val (viewModel, _) = createViewModel()
        assertEquals(NutritionContent.NoTarget, viewModel.stateFlow.value.content)
    }

    @Test
    fun `picking a custom day type gives today its targets and name`() = vmTest {
        db.dayTypes.value += DayType("refeed-1", "Refeed", 4, 8, 2, null, null, null, 2)
        val (viewModel, _) = createViewModel()

        viewModel.trySendAction(NutritionAction.DayChipClick)
        viewModel.trySendAction(NutritionAction.PickDayType("refeed-1"))
        runCurrent()

        assertEquals(DayKind.Other, viewModel.loaded.dayKind)
        assertEquals("Refeed", viewModel.stateFlow.value.customDayName)
        assertEquals(listOf(4, 8, 2), viewModel.loaded.rows.map { it.target })
    }

    @Test
    fun `Edit my regimen closes the sheet and opens My regimen`() = vmTest {
        val (viewModel, events) = createViewModel()

        viewModel.trySendAction(NutritionAction.DayChipClick)
        viewModel.trySendAction(NutritionAction.EditRegimenClick)
        runCurrent()

        assertFalse(viewModel.stateFlow.value.isPickingDayType)
        assertEquals(listOf<NutritionEvent>(NutritionEvent.OpenMyRegimen), events)
    }

    @Test
    fun `the last meal time comes from the regimen`() = vmTest {
        val (viewModel, _) = createViewModel()
        assertNull(viewModel.stateFlow.value.lastMeal)

        db.regimen.value = db.regimen.value?.copy(lastMealMinutes = 17 * 60 + 30)
        runCurrent()

        assertEquals(LocalTime.of(17, 30), viewModel.stateFlow.value.lastMeal)
    }

    @Test
    fun `the macros target follows the day type's saved kcal, and the blocks' kcal without one`() = vmTest {
        val (viewModel, _) = createViewModel()
        assertEquals(1700, viewModel.loaded.macrosTargetKcal)

        viewModel.trySendAction(NutritionAction.PickDayType(DayType.REST))
        runCurrent()
        assertEquals(1500, viewModel.loaded.macrosTargetKcal)

        // Blocks set by hand in My regimen clear the saved kcal: the blocks' kcal is the target.
        db.dayTypes.value = db.dayTypes.value.map { if (it.id == DayType.TRAINING) it.copy(calcKcal = null) else it }
        viewModel.trySendAction(NutritionAction.PickDayType(DayType.TRAINING))
        runCurrent()
        assertEquals(1670, viewModel.loaded.macrosTargetKcal)
    }

    @Test
    fun `a past day shows its own log, logs there, and today keeps its own`() = vmTest {
        val (viewModel, events) = createViewModel()
        val monday = LocalDate.of(2026, 12, 7)
        viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, 1.0))
        runCurrent()

        viewModel.trySendAction(NutritionAction.SelectDate(monday.minusDays(1)))
        runCurrent()
        assertEquals(monday.minusDays(1), viewModel.stateFlow.value.date)
        assertFalse(viewModel.stateFlow.value.isToday)
        assertEquals(0.0, viewModel.loaded.row(Macro.Protein).eaten, 0.0)

        viewModel.trySendAction(NutritionAction.Adjust(Macro.Protein, 2.0))
        runCurrent()
        assertEquals(2.0, viewModel.loaded.row(Macro.Protein).eaten, 0.0)
        assertEquals(setOf(monday, monday.minusDays(1)), viewModel.stateFlow.value.loggedDays)

        viewModel.trySendAction(NutritionAction.AddFoodClick)
        runCurrent()
        assertEquals(NutritionEvent.OpenAddFood(monday.minusDays(1)), events.last())

        viewModel.trySendAction(NutritionAction.SelectDate(monday))
        runCurrent()
        assertTrue(viewModel.stateFlow.value.isToday)
        assertEquals(1.0, viewModel.loaded.row(Macro.Protein).eaten, 0.0)
        viewModel.trySendAction(NutritionAction.AddFoodClick)
        runCurrent()
        assertEquals(NutritionEvent.OpenAddFood(null), events.last())
    }

    @Test
    fun `days after today can't be chosen`() = vmTest {
        val (viewModel, _) = createViewModel()

        viewModel.trySendAction(NutritionAction.SelectDate(LocalDate.of(2026, 12, 9)))
        runCurrent()

        assertEquals(LocalDate.of(2026, 12, 7), viewModel.stateFlow.value.date)
        assertTrue(viewModel.stateFlow.value.isToday)
    }

    @Test
    fun `a chosen past day stays when the day turns`() = vmTest {
        clock.now = Instant.parse("2026-12-07T23:50:00Z")
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(NutritionAction.SelectDate(LocalDate.of(2026, 12, 6)))
        runCurrent()

        clock.now = Instant.parse("2026-12-08T00:00:01Z")
        advanceTimeBy(10 * 60 * 1000L + 1)
        runCurrent()

        assertEquals(LocalDate.of(2026, 12, 6), viewModel.stateFlow.value.date)
        assertEquals(DayKind.Training, viewModel.loaded.dayKind)
    }
}
