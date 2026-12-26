package dev.tomislavmiksik.peak.ui.meals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.meals.SavedMealRepositoryImpl
import dev.tomislavmiksik.peak.core.data.nutrition.NutritionRepositoryImpl
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.testing.FakeNutritionDb
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** Saved meals' ViewModel over the real repositories and in-memory tables (TOM-117). */
@OptIn(ExperimentalCoroutinesApi::class)
class SavedMealsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val db = FakeNutritionDb().apply { onboarded() }
    private val clock = MutableClock(Instant.parse("2026-12-07T12:00:00Z"))
    private val monday = LocalDate.of(2026, 12, 7)
    private val nutrition = NutritionRepositoryImpl(
        db.blockLogDao, db.foodDao, db.dailyTargetDao, db.regimenDao, db.weekScheduleDao, db.transactor, clock,
    )
    private val meals = SavedMealRepositoryImpl(db.savedMealDao, db.foodDao, db.transactor, clock)
    private val notices = MealNotices()
    private val viewModels = mutableListOf<SavedMealsViewModel>()
    private val chicken = FoodItem(
        2646170, "Chicken", null, FoodOrigin.Usda, 112.0, MacroGrams(protein = 22.5, carb = 0.0, fat = 1.93),
    )
    private val lunch = Meal(name = "Lunch", items = listOf(MealItem.of(chicken, 200.0)))

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vmTest(body: suspend TestScope.() -> Unit): TestResult = runTest(dispatcher) {
        try {
            body()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.createViewModel(date: LocalDate? = null): Pair<SavedMealsViewModel, List<SavedMealsEvent>> {
        val viewModel = SavedMealsViewModel(
            SavedStateHandle(mapOf(SavedMealsViewModel.DATE to date?.toString())),
            meals,
            nutrition,
            PeakPreferencesDataSource(InMemoryDataStore()),
            notices,
            clock,
        ).also { viewModels += it }
        val events = mutableListOf<SavedMealsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        runCurrent()
        return viewModel to events
    }

    private val SavedMealsViewModel.meals: List<Meal>
        get() = (stateFlow.value.content as SavedMealsContent.Loaded).meals
    private val SavedMealsViewModel.editor: MealEditor get() = requireNotNull(stateFlow.value.editor)

    private fun TestScope.send(viewModel: SavedMealsViewModel, vararg actions: SavedMealsAction) {
        actions.forEach(viewModel::trySendAction)
        runCurrent()
    }

    @Test
    fun `a new meal needs a name and a food, and Save trims it and closes the editor`() = vmTest {
        val (viewModel, events) = createViewModel()
        assertTrue(viewModel.meals.isEmpty())

        send(viewModel, SavedMealsAction.NewMeal, SavedMealsAction.Editor.NameChange(" Lunch "))
        assertFalse(viewModel.editor.canSave)
        send(viewModel, SavedMealsAction.Editor.AddFood)
        assertEquals(listOf<SavedMealsEvent>(SavedMealsEvent.OpenAddFood), events)
        notices.postPicked(MealItem.of(chicken, 200.0))
        runCurrent()
        assertNull(notices.picked.value)
        assertEquals(" Lunch ", viewModel.editor.name)
        assertTrue(viewModel.editor.canSave)

        send(
            viewModel,
            SavedMealsAction.Editor.SlotChange("  "),
            SavedMealsAction.Editor.ToggleRest,
            SavedMealsAction.Editor.Save,
        )
        assertNull(viewModel.stateFlow.value.editor)
        assertEquals(lunch.copy(id = 1, onRest = false), viewModel.meals.single())
        assertTrue(db.logs.value.isEmpty())
    }

    @Test
    fun `changing grams works the food out again, and Cancel stores nothing`() = vmTest {
        meals.save(lunch)
        val (viewModel, _) = createViewModel()
        send(viewModel, SavedMealsAction.Edit(viewModel.meals.single()), SavedMealsAction.Editor.GramsChange(0, 100))
        assertEquals(112.0, viewModel.editor.kcal, 1e-9)
        send(viewModel, SavedMealsAction.Editor.Remove(0))
        assertFalse(viewModel.editor.canSave)
        send(viewModel, SavedMealsAction.Editor.Cancel)
        assertEquals(224.0, viewModel.meals.single().kcal, 1e-9)
    }

    @Test
    fun `a meal is changed only while it differs from the saved one, or from an empty one`() = vmTest {
        meals.save(lunch)
        val (viewModel, _) = createViewModel()
        send(viewModel, SavedMealsAction.Edit(viewModel.meals.single()))
        assertFalse(viewModel.editor.isChanged)
        send(viewModel, SavedMealsAction.Editor.GramsChange(0, 100))
        assertTrue(viewModel.editor.isChanged)
        send(viewModel, SavedMealsAction.Editor.GramsChange(0, 200))
        assertFalse(viewModel.editor.isChanged)
        send(viewModel, SavedMealsAction.Editor.DeleteClick)
        assertFalse("the Delete question is no change", viewModel.editor.isChanged)
        send(viewModel, SavedMealsAction.Editor.Cancel, SavedMealsAction.NewMeal)
        assertFalse(viewModel.editor.isChanged)
        send(viewModel, SavedMealsAction.Editor.ToggleRest)
        assertTrue(viewModel.editor.isChanged)
    }

    @Test
    fun `Delete asks first`() = vmTest {
        meals.save(lunch)
        val (viewModel, _) = createViewModel()
        send(viewModel, SavedMealsAction.Edit(viewModel.meals.single()), SavedMealsAction.Editor.DeleteClick)
        assertTrue(viewModel.editor.isConfirmingDelete)
        send(viewModel, SavedMealsAction.Editor.DeleteCancel)
        assertEquals(1, viewModel.meals.size)
        send(viewModel, SavedMealsAction.Editor.DeleteClick, SavedMealsAction.Editor.DeleteConfirm)
        assertTrue(viewModel.meals.isEmpty())
        assertNull(viewModel.stateFlow.value.editor)
    }

    @Test
    fun `a failed save keeps the editor open with its draft`() = vmTest {
        val (viewModel, _) = createViewModel()
        send(viewModel, SavedMealsAction.NewMeal, SavedMealsAction.Editor.NameChange("Lunch"))
        notices.postPicked(MealItem.of(chicken, 200.0))
        runCurrent()
        db.failWrites = true
        send(viewModel, SavedMealsAction.Editor.Save)
        assertTrue(viewModel.editor.hasFailed)
        assertTrue(viewModel.editor.canSave)
        assertEquals("Lunch", viewModel.editor.name)
        db.failWrites = false
        send(viewModel, SavedMealsAction.Editor.Save)
        assertEquals("Lunch", viewModel.meals.single().name)
    }

    @Test
    fun `Log logs once to today and hands Nutrition the Undo`() = vmTest {
        meals.save(lunch)
        val (viewModel, events) = createViewModel()
        val meal = viewModel.meals.single()
        send(viewModel, SavedMealsAction.Log(meal), SavedMealsAction.Log(meal))
        assertEquals(monday, db.logs.value.single().date)
        assertEquals(listOf<SavedMealsEvent>(SavedMealsEvent.Logged), events)
        assertEquals(db.logs.value.map { it.id }, notices.logged.value?.entryIds)
    }

    @Test
    fun `Log logs to the past day Nutrition shows`() = vmTest {
        meals.save(lunch)
        val saturday = monday.minusDays(2)
        val (viewModel, _) = createViewModel(date = saturday)
        assertEquals(saturday, viewModel.stateFlow.value.pastDay)
        send(viewModel, SavedMealsAction.Log(viewModel.meals.single()))
        assertEquals(saturday, db.logs.value.single().date)
    }

    @Test
    fun `a failed log says so and can be tried again`() = vmTest {
        meals.save(lunch)
        val (viewModel, events) = createViewModel()
        db.failWrites = true
        send(viewModel, SavedMealsAction.Log(viewModel.meals.single()))
        assertEquals(listOf<SavedMealsEvent>(SavedMealsEvent.ShowLogFailed), events)
        assertNull(notices.logged.value)
        db.failWrites = false
        send(viewModel, SavedMealsAction.Log(viewModel.meals.single()))
        assertNotNull(notices.logged.value)
    }

    @Test
    fun `the chips filter by day type`() {
        val training = lunch.copy(onRest = false)
        val neither = training.copy(onTraining = false)
        assertEquals(listOf(true, true, false), MealFilter.entries.map { it.matches(training) })
        assertEquals(listOf(true, true, true), MealFilter.entries.map { it.matches(lunch) })
        assertEquals(listOf(true, false, false), MealFilter.entries.map { it.matches(neither) })
    }
}
