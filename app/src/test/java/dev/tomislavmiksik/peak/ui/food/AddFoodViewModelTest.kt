package dev.tomislavmiksik.peak.ui.food

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.food.localIdOf
import dev.tomislavmiksik.peak.core.data.nutrition.NutritionRepositoryImpl
import dev.tomislavmiksik.peak.core.domain.model.BarcodeResult
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.FoodSourceFilter
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.OnlineFoods
import dev.tomislavmiksik.peak.core.domain.repository.FoodRepository
import dev.tomislavmiksik.peak.testing.FakeNutritionDb
import dev.tomislavmiksik.peak.ui.meals.MealNotices
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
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
    private val mealNotices = MealNotices()
    private val searches = mutableListOf<Pair<String, Boolean>>()
    private val sources = mutableListOf<FoodSourceFilter>()
    private val lookups = mutableListOf<String>()
    private val links = mutableMapOf<String, Long>()
    private var barcodes: (String) -> BarcodeResult = { BarcodeResult.NotFound(it) }
    private var online: OnlineFoods = OnlineFoods.Unreachable
    private val onlineSearches = mutableListOf<String>()

    /** How long the fake search takes to answer for a text (change 0024); 0 answers at once. */
    private var searchDelayMs: (String) -> Long = { 0L }

    /** The texts whose search answered, in order. */
    private val answered = mutableListOf<String>()
    private var photo: (FoodItem) -> String? = { null }
    private val photoReads = mutableListOf<FoodItem>()
    private val foods = object : FoodRepository {
        override fun search(query: String, croatian: Boolean, source: FoodSourceFilter): Flow<PagingData<FoodItem>> {
            searches += query to croatian
            sources += source
            return flow {
                delay(searchDelayMs(query))
                answered += query
                emit(PagingData.empty())
            }
        }

        override suspend fun photoUrl(food: FoodItem): String? {
            photoReads += food
            return photo(food)
        }

        override suspend fun lookupBarcode(code: String): BarcodeResult {
            lookups += code
            return barcodes(code)
        }

        override suspend fun searchOnline(terms: String): OnlineFoods {
            onlineSearches += terms
            return online
        }

        override suspend fun localFoodId(food: FoodItem): Long = db.foodDao.localIdOf(food)

        override suspend fun localFoodIdsByName(names: Set<String>): Map<String, Long> = emptyMap()

        override suspend fun linkBarcode(code: String, foodId: Long) {
            links[code] = foodId
        }
    }
    private val skyr = FoodItem(
        id = 0,
        name = "Skyr natur",
        nameHr = null,
        origin = FoodOrigin.OpenFoodFacts,
        kcalPer100g = 62.0,
        per100g = MacroGrams(protein = 11.0, carb = 4.0, fat = 0.2),
        barcode = "3850108031454",
        brand = "z bregov",
    )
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

    private fun TestScope.createViewModel(
        fromNutrition: Boolean = true,
        date: LocalDate? = null,
        forMeal: Boolean = false,
    ): Pair<AddFoodViewModel, List<AddFoodEvent>> {
        val viewModel = AddFoodViewModel(
            SavedStateHandle(
                mapOf(
                    AddFoodViewModel.FROM_NUTRITION to fromNutrition,
                    AddFoodViewModel.DATE to date?.toString(),
                    AddFoodViewModel.FOR_MEAL to forMeal,
                ),
            ),
            foods,
            repository,
            preferences,
            notices,
            mealNotices,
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
        assertFalse(viewModel.sheet.isChanged)

        viewModel.trySendAction(AddFoodAction.Plus)
        runCurrent()
        assertEquals(110, viewModel.sheet.grams)
        assertTrue(viewModel.sheet.isChanged)
        assertEquals(123.2, viewModel.sheet.kcal, 1e-9)

        viewModel.trySendAction(AddFoodAction.Minus)
        runCurrent()
        assertFalse(viewModel.sheet.isChanged)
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
    fun `for a meal the food goes to the editor and isn't logged, and a barcode is still linked`() = vmTest {
        val (viewModel, events) = createViewModel(fromNutrition = false, forMeal = true)
        assertTrue(viewModel.stateFlow.value.isForMeal)
        viewModel.trySendAction(AddFoodAction.QueryChange("3850999000010"))
        advanceTimeBy(1_000)
        runCurrent()
        viewModel.trySendAction(AddFoodAction.LinkBarcode)
        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        viewModel.trySendAction(AddFoodAction.GramsChange("200"))
        viewModel.trySendAction(AddFoodAction.Add)
        runCurrent()

        val picked = requireNotNull(mealNotices.picked.value)
        assertEquals(chicken, picked.food)
        assertEquals(200.0, picked.grams, 0.0)
        assertEquals(224.0, picked.kcal, 1e-9)
        assertEquals(listOf<AddFoodEvent>(AddFoodEvent.PickedForMeal), events)
        assertTrue(db.logs.value.isEmpty())
        assertNull(notices.pending.value)
        assertEquals(db.foods.value.single().id, links["3850999000010"])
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
        testScheduler.advanceTimeBy(400)
        runCurrent()
        assertEquals(listOf("" to true), searches)

        viewModel.trySendAction(AddFoodAction.QueryChange("pile"))
        viewModel.trySendAction(AddFoodAction.QueryChange("pileca"))
        testScheduler.advanceTimeBy(400)
        runCurrent()
        assertEquals(listOf("" to true, "pileca" to true), searches)

        preferences.setTracking(NutritionTracking.Macros)
        runCurrent()
        assertEquals(NutritionTracking.Macros, viewModel.stateFlow.value.tracking)
        assertEquals(BlockSizes.DEFAULT, viewModel.stateFlow.value.sizes)
    }

    // Change 0019: barcodes, source chips and Open Food Facts online.

    @Test
    fun `a typed barcode is looked up once it settles and opens the sheet`() = vmTest {
        barcodes = { BarcodeResult.Found(skyr) }
        val (viewModel, _) = createViewModel()
        "3850108031454".indices.forEach { end ->
            viewModel.trySendAction(AddFoodAction.QueryChange("3850108031454".substring(0, end + 1)))
        }
        runCurrent()
        assertEquals(BarcodeState.Looking("3850108031454"), viewModel.stateFlow.value.barcode)
        testScheduler.advanceTimeBy(500)
        runCurrent()

        assertEquals(listOf("3850108031454"), lookups)
        assertEquals(skyr, viewModel.sheet.food)
        assertNull(viewModel.stateFlow.value.barcode)
        assertEquals("", viewModel.stateFlow.value.query)
    }

    @Test
    fun `a scanned code is looked up at once, as if typed`() = vmTest {
        barcodes = { BarcodeResult.Found(skyr) }
        val (viewModel, events) = createViewModel()
        viewModel.trySendAction(AddFoodAction.Scan)
        runCurrent()
        assertEquals(listOf(AddFoodEvent.OpenScanner), events)

        viewModel.trySendAction(AddFoodAction.Scanned("3850108031454"))
        runCurrent()
        assertEquals(listOf("3850108031454"), lookups)
        assertEquals(skyr, viewModel.sheet.food)
    }

    @Test
    fun `digits without a valid check digit are searched as text, not looked up`() {
        assertTrue(AddFoodViewModel.isBarcode("3850108031454"))
        assertTrue(AddFoodViewModel.isBarcode("3850999000010"))
        assertTrue(AddFoodViewModel.isBarcode("96385074"))
        assertFalse(AddFoodViewModel.isBarcode("3850999000012"))
        assertFalse(AddFoodViewModel.isBarcode("38501080"))
        assertFalse(AddFoodViewModel.isBarcode("1234567"))
        assertFalse(AddFoodViewModel.isBarcode("385010803145a"))
    }

    @Test
    fun `an unknown barcode is linked to the food added next`() = vmTest {
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(AddFoodAction.Scanned("3850999000010"))
        runCurrent()
        assertEquals(BarcodeState.NotFound("3850999000010"), viewModel.stateFlow.value.barcode)

        viewModel.trySendAction(AddFoodAction.LinkBarcode)
        runCurrent()
        assertEquals("3850999000010", viewModel.stateFlow.value.linking)
        assertNull(viewModel.stateFlow.value.barcode)
        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        viewModel.trySendAction(AddFoodAction.Add)
        runCurrent()

        assertEquals(mapOf("3850999000010" to db.foods.value.single().id), links)
        assertNull(viewModel.stateFlow.value.linking)
    }

    @Test
    fun `offline is not "not found", and Retry looks again`() = vmTest {
        barcodes = { BarcodeResult.Unreachable(it) }
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(AddFoodAction.Scanned("3850999000010"))
        runCurrent()
        assertEquals(BarcodeState.Offline("3850999000010"), viewModel.stateFlow.value.barcode)

        barcodes = { BarcodeResult.NotFound(it) }
        viewModel.trySendAction(AddFoodAction.BarcodeRetry)
        runCurrent()
        assertEquals(BarcodeState.NotFound("3850999000010"), viewModel.stateFlow.value.barcode)
        assertEquals(2, lookups.size)
    }

    @Test
    fun `the source chip filters the search`() = vmTest {
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(AddFoodAction.LanguageKnown(croatian = false))
        testScheduler.advanceTimeBy(400)
        runCurrent()
        viewModel.trySendAction(AddFoodAction.SourceChange(FoodSourceFilter.Usda))
        runCurrent()
        assertEquals(listOf(FoodSourceFilter.All, FoodSourceFilter.Usda), sources)
        assertEquals(FoodSourceFilter.Usda, viewModel.stateFlow.value.source)
    }

    @Test
    fun `online search runs on a tap, says offline, and resets when the words change`() = vmTest {
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(AddFoodAction.QueryChange("skyr"))
        viewModel.trySendAction(AddFoodAction.SearchOnline)
        runCurrent()
        assertEquals(OnlineState.Offline, viewModel.stateFlow.value.online)

        online = OnlineFoods.Found(listOf(skyr))
        viewModel.trySendAction(AddFoodAction.SearchOnline)
        runCurrent()
        assertEquals(OnlineState.Found(listOf(skyr)), viewModel.stateFlow.value.online)
        assertEquals(listOf("skyr", "skyr"), onlineSearches)

        viewModel.trySendAction(AddFoodAction.QueryChange("skyr natur"))
        runCurrent()
        assertNull(viewModel.stateFlow.value.online)
    }

    @Test
    fun `opened from Nutrition on a past day, Add logs to that day`() = vmTest {
        val sunday = LocalDate.of(2026, 12, 6)
        val (viewModel, events) = createViewModel(date = sunday)
        assertTrue(viewModel.stateFlow.value.isPastDay)
        assertEquals(sunday, viewModel.stateFlow.value.date)

        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        viewModel.trySendAction(AddFoodAction.Add)
        runCurrent()

        assertEquals(sunday, db.logs.value.single().date)
        assertEquals(sunday, viewModel.stateFlow.value.date)
        assertTrue(events.single() is AddFoodEvent.Added)
    }

    // Change 0024: search on every keystroke, and the product photo.

    @Test
    fun `every keystroke searches at once, without waiting for typing to pause`() = vmTest {
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(AddFoodAction.LanguageKnown(croatian = false))
        runCurrent()
        "ban".indices.forEach { end ->
            viewModel.trySendAction(AddFoodAction.QueryChange("ban".substring(0, end + 1)))
            runCurrent()
        }

        assertEquals(listOf("", "b", "ba", "ban"), searches.map { it.first })
        assertEquals(listOf("", "b", "ba", "ban"), answered)
    }

    @Test
    fun `an older search answering late never replaces the newer list`() = vmTest {
        searchDelayMs = { if (it == "chicken") 1_000L else 0L }
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(AddFoodAction.LanguageKnown(croatian = false))
        runCurrent()
        viewModel.trySendAction(AddFoodAction.QueryChange("chicken"))
        runCurrent()
        viewModel.trySendAction(AddFoodAction.QueryChange("banana"))
        runCurrent()
        testScheduler.advanceTimeBy(2_000)
        runCurrent()

        assertEquals(listOf("", "chicken", "banana"), searches.map { it.first })
        assertEquals(listOf("", "banana"), answered)
    }

    @Test
    fun `an Open Food Facts product's sheet gets its photo, a USDA food's asks for none`() = vmTest {
        photo = { "https://images.openfoodfacts.org/images/products/385/010/803/1454/front_hr.3.200.jpg" }
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(AddFoodAction.Pick(skyr))
        runCurrent()
        assertEquals(
            "https://images.openfoodfacts.org/images/products/385/010/803/1454/front_hr.3.200.jpg",
            viewModel.sheet.photoUrl,
        )

        viewModel.trySendAction(AddFoodAction.SheetDismiss)
        viewModel.trySendAction(AddFoodAction.Pick(chicken))
        runCurrent()
        assertNull(viewModel.sheet.photoUrl)
        assertEquals(listOf(skyr), photoReads)
    }

    @Test
    fun `offline or without a photo, the sheet stays as it is`() = vmTest {
        photo = { throw java.io.IOException("offline") }
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(AddFoodAction.Pick(skyr))
        runCurrent()
        assertNull(viewModel.sheet.photoUrl)
        assertEquals("100", viewModel.sheet.gramsText)

        photo = { null }
        viewModel.trySendAction(AddFoodAction.SheetDismiss)
        viewModel.trySendAction(AddFoodAction.Pick(skyr))
        runCurrent()
        assertNull(viewModel.sheet.photoUrl)
    }
}
