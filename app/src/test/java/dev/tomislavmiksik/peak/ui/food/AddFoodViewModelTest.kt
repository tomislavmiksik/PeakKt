package dev.tomislavmiksik.peak.ui.food

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.nutrition.NutritionRepositoryImpl
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.repository.FoodRepository
import dev.tomislavmiksik.peak.testing.FakeNutritionDb
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** Add food's sheet: grams, shortcuts, range and adding to today (TOM-116). */
@OptIn(ExperimentalCoroutinesApi::class)
class AddFoodViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val db = FakeNutritionDb().apply { onboarded() }
    private val clock = MutableClock(Instant.parse("2026-12-07T12:00:00Z"))
    private val repository = NutritionRepositoryImpl(
        db.blockLogDao, db.foodDao, db.dailyTargetDao, db.regimenDao, db.weekScheduleDao, db.transactor, clock,
    )
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())
    private val notices = AddedFoodNotices()
    private val searches = mutableListOf<Pair<String, Boolean>>()
    private val foods = object : FoodRepository {
        override fun search(query: String, croatian: Boolean): Flow<PagingData<FoodItem>> {
            searches += query to croatian
            return flowOf(PagingData.empty())
        }
    }
    private val chicken = FoodItem(
        id = 2646170,
        name = "Chicken, breast, boneless, skinless, raw",
        nameHr = "Pileća prsa, bez kosti i kože, sirova",
        origin = FoodOrigin.Usda,
        kcalPer100g = 112.0,
        per100g = MacroGrams(protein = 22.5, carb = 0.0, fat = 1.93),
    )
    private val viewModels = mutableListOf<AddFoodViewModel>()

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

    private fun TestScope.createViewModel(fromNutrition: Boolean = true): Pair<AddFoodViewModel, List<AddFoodEvent>> {
        val viewModel = AddFoodViewModel(
            SavedStateHandle(mapOf(AddFoodViewModel.FROM_NUTRITION to fromNutrition)),
            foods,
            repository,
            preferences,
            notices,
            clock,
        ).also { viewModels += it }
        val events = mutableListOf<AddFoodEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.results.collect {} }
        runCurrent()
        return viewModel to events
    }

    private val AddFoodViewModel.sheet: FoodSheet get() = requireNotNull(stateFlow.value.sheet)

    @Test
    fun `the stepper starts at 100 g and moves in 10 g steps`() = vmTest {
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        runCurrent()
        assertEquals(100, viewModel.sheet.grams)
        assertEquals(112.0, viewModel.sheet.kcal, 1e-9)

        viewModel.trySendAction(AddFoodAction.Plus)
        runCurrent()
        assertEquals(110, viewModel.sheet.grams)
        assertEquals(123.2, viewModel.sheet.kcal, 1e-9)

        viewModel.trySendAction(AddFoodAction.Minus)
        viewModel.trySendAction(AddFoodAction.Minus)
        runCurrent()
        assertEquals(90, viewModel.sheet.grams)
    }

    @Test
    fun `shortcuts are half, one and two protein blocks of chicken`() = vmTest {
        val (viewModel, _) = createViewModel()
        val blocks = requireNotNull(chicken.blocks(viewModel.stateFlow.value.sizes))
        assertEquals(Macro.Protein, blocks.macro)
        assertEquals(111, blocks.gramsPerBlock)
        assertEquals(listOf(FoodShortcut(0.5, 56), FoodShortcut(1.0, 111), FoodShortcut(2.0, 222)), blocks.shortcuts)

        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        viewModel.trySendAction(AddFoodAction.Shortcut(222))
        runCurrent()
        assertEquals(222, viewModel.sheet.grams)
        assertEquals(49.95, viewModel.sheet.macros.protein, 1e-9)
    }

    @Test
    fun `grams outside 1 to 2000 can't be added`() = vmTest {
        val (viewModel, events) = createViewModel()
        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        viewModel.trySendAction(AddFoodAction.GramsChange("2500"))
        runCurrent()
        assertFalse(viewModel.sheet.isValid)
        viewModel.trySendAction(AddFoodAction.Add)
        runCurrent()
        assertTrue(events.isEmpty())
        assertTrue(db.logs.value.isEmpty())

        viewModel.trySendAction(AddFoodAction.GramsChange("0"))
        runCurrent()
        assertFalse(viewModel.sheet.isValid)
        viewModel.trySendAction(AddFoodAction.GramsChange("1a50"))
        runCurrent()
        assertEquals("150", viewModel.sheet.gramsText)
        assertTrue(viewModel.sheet.isValid)
    }

    @Test
    fun `Add logs the exact grams with kcal and hands the entry to Nutrition today`() = vmTest {
        val (viewModel, events) = createViewModel()
        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        viewModel.trySendAction(AddFoodAction.Shortcut(222))
        viewModel.trySendAction(AddFoodAction.Add)
        runCurrent()

        val entry = db.logs.value.single()
        assertEquals(LocalDate.of(2026, 12, 7), entry.date)
        assertEquals(222.0, entry.foodGrams!!, 0.0)
        assertEquals(248.64, entry.kcal, 1e-9)
        assertEquals(49.95, entry.proteinG, 1e-9)
        assertEquals("Chicken, breast, boneless, skinless, raw", db.foods.value.single().name)
        assertEquals("Pileća prsa, bez kosti i kože, sirova", db.foods.value.single().nameHr)

        val added = (events.single() as AddFoodEvent.Added).undo
        assertEquals(added, notices.pending.value)
        assertNull(viewModel.stateFlow.value.sheet)
    }

    @Test
    fun `opened from Home, nothing is handed to Nutrition today`() = vmTest {
        val (viewModel, events) = createViewModel(fromNutrition = false)
        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        viewModel.trySendAction(AddFoodAction.Add)
        runCurrent()
        assertTrue(events.single() is AddFoodEvent.Added)
        assertNull(notices.pending.value)
    }

    @Test
    fun `a failed write keeps the sheet and says so`() = vmTest {
        val (viewModel, events) = createViewModel()
        db.failWrites = true
        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        viewModel.trySendAction(AddFoodAction.Add)
        runCurrent()
        assertEquals(listOf(AddFoodEvent.ShowAddFailed), events)
        assertEquals(chicken, viewModel.sheet.food)
        assertFalse(viewModel.stateFlow.value.isAdding)
    }

    @Test
    fun `search waits for the language, then follows the typed text and tracking`() = vmTest {
        val (viewModel, _) = createViewModel()
        assertTrue(searches.isEmpty())
        viewModel.trySendAction(AddFoodAction.LanguageKnown(croatian = true))
        testScheduler.advanceTimeBy(200)
        runCurrent()
        assertEquals(listOf("" to true), searches)

        viewModel.trySendAction(AddFoodAction.QueryChange("pile"))
        viewModel.trySendAction(AddFoodAction.QueryChange("pileca"))
        testScheduler.advanceTimeBy(200)
        runCurrent()
        assertEquals(listOf("" to true, "pileca" to true), searches)

        preferences.setTracking(NutritionTracking.Macros)
        runCurrent()
        assertEquals(NutritionTracking.Macros, viewModel.stateFlow.value.tracking)
        assertEquals(BlockSizes.DEFAULT, viewModel.stateFlow.value.sizes)
    }
}
