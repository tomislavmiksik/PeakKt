package dev.tomislavmiksik.peak.ui.food

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.FoodMath
import dev.tomislavmiksik.peak.core.domain.model.BarcodeResult
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.FoodSourceFilter
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.OnlineFoods
import dev.tomislavmiksik.peak.core.domain.repository.FoodRepository
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.meals.MealNotices
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/**
 * Add food (TOM-116): search the foods, pick one, choose grams and add it to today. Barcodes,
 * source chips and Open Food Facts online (change 0019). Opened from the meal editor, it hands the
 * food to the meal instead (TOM-117).
 */
@Suppress("LongParameterList") // Its repositories, and where the food goes: the log or a meal.
@HiltViewModel
class AddFoodViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val foodRepository: FoodRepository,
    private val nutritionRepository: NutritionRepository,
    preferences: PeakPreferencesDataSource,
    private val notices: AddedFoodNotices,
    private val mealNotices: MealNotices,
    private val clock: Clock,
) : BaseViewModel<AddFoodState, AddFoodEvent, AddFoodAction>(initialState = AddFoodState()) {

    /** Whether Add food was opened from Nutrition today, which then shows the "Added" snackbar. */
    private val fromNutrition: Boolean = savedStateHandle.get<Boolean>(FROM_NUTRITION) ?: false

    /** The past day Nutrition shows (TOM-152); null adds to today. */
    private val pastDay: LocalDate? = savedStateHandle.get<String>(DATE)?.let(LocalDate::parse)

    /** Whether the meal editor opened Add food: the food goes to the meal and isn't logged (TOM-117). */
    private val forMeal: Boolean = savedStateHandle.get<Boolean>(FOR_MEAL) ?: false

    private val query = MutableStateFlow("")
    private val croatian = MutableStateFlow<Boolean?>(null)
    private val retries = MutableStateFlow(0)
    private val source = MutableStateFlow(FoodSourceFilter.All)
    private var barcodeJob: Job? = null
    private var onlineJob: Job? = null
    private var photoJob: Job? = null

    /**
     * The foods for the typed text, paged; waits for the screen to say which language it shows.
     * Every keystroke searches (change 0024): a new text cancels the search before it, so an
     * older search finishing late never replaces the newer list.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val results: Flow<PagingData<FoodItem>> = combine(
        query,
        croatian.filterNotNull(),
        source,
        retries,
    ) { text, inCroatian, from, _ -> Triple(text, inCroatian, from) }
        .flatMapLatest { (text, inCroatian, from) -> foodRepository.search(text, inCroatian, from) }
        .cachedIn(viewModelScope)

    init {
        update { copy(isForMeal = forMeal) }
        pastDay?.let { update { copy(date = it, isPastDay = true) } }
        preferences.trackingFlow
            .onEach { trySendAction(AddFoodAction.Internal.TrackingLoaded(it)) }
            .launchIn(viewModelScope)
        // The day's block sizes, for "1 P = 111 g" and the shortcuts; the regimen's defaults until read.
        (pastDay?.let(nutritionRepository::day) ?: nutritionRepository.today)
            .onEach { day ->
                day.targets?.let { trySendAction(AddFoodAction.Internal.SizesLoaded(it.sizes, day.date)) }
            }
            .catch { e -> if (e !is SQLiteException && e !is IOException) throw e }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: AddFoodAction) {
        when (action) {
            is AddFoodAction.QueryChange -> queryChange(action.text)
            is AddFoodAction.SourceChange -> {
                source.value = action.source
                update { copy(source = action.source) }
            }
            AddFoodAction.Scan -> sendEvent(AddFoodEvent.OpenScanner)
            is AddFoodAction.Scanned -> {
                query.value = action.code
                update { copy(query = action.code) }
                lookUp(action.code, wait = false)
            }
            AddFoodAction.BarcodeRetry -> state.barcode?.code?.let { lookUp(it, wait = false) }
            AddFoodAction.LinkBarcode -> linkBarcode()
            AddFoodAction.CancelLinking -> update { copy(linking = null) }
            AddFoodAction.SearchOnline -> searchOnline()
            is AddFoodAction.LanguageKnown -> croatian.value = action.croatian
            AddFoodAction.Retry -> retries.value += 1
            is AddFoodAction.Pick -> openSheet(action.food)
            AddFoodAction.SheetDismiss -> {
                photoJob?.cancel()
                update { copy(sheet = null) }
            }
            is AddFoodAction.GramsChange -> updateSheet {
                copy(gramsText = action.text.filter(Char::isDigit).take(GRAMS_DIGITS))
            }
            AddFoodAction.Minus -> step(-FoodMath.STEP_GRAMS)
            AddFoodAction.Plus -> step(FoodMath.STEP_GRAMS)
            is AddFoodAction.Shortcut -> updateSheet { copy(gramsText = action.grams.toString()) }
            AddFoodAction.Add -> add()
            is AddFoodAction.Internal.TrackingLoaded -> update { copy(tracking = action.tracking) }
            is AddFoodAction.Internal.SizesLoaded -> update { copy(sizes = action.sizes, date = action.date) }
        }
    }

    private fun queryChange(text: String) {
        query.value = text
        onlineJob?.cancel()
        barcodeJob?.cancel()
        update { copy(query = text, online = null, barcode = null) }
        if (isBarcode(text)) lookUp(text, wait = true)
    }

    /** Looks [code] up; [wait] lets a typed code settle first, so its first 8 digits aren't looked up. */
    private fun lookUp(code: String, wait: Boolean) {
        barcodeJob?.cancel()
        update { copy(barcode = BarcodeState.Looking(code)) }
        barcodeJob = viewModelScope.launch {
            if (wait) delay(BARCODE_SETTLE_MS)
            val result = try {
                foodRepository.lookupBarcode(code)
            } catch (_: SQLiteException) {
                BarcodeResult.Unreachable(code)
            } catch (_: IOException) {
                BarcodeResult.Unreachable(code)
            }
            when (result) {
                is BarcodeResult.Found -> {
                    // The list behind the sheet goes back to browsing.
                    query.value = ""
                    update { copy(barcode = null, query = "") }
                    openSheet(result.food)
                }
                is BarcodeResult.NotFound -> update { copy(barcode = BarcodeState.NotFound(code)) }
                is BarcodeResult.Unreachable -> update { copy(barcode = BarcodeState.Offline(code)) }
            }
        }
    }

    /** Opens the sheet on [food], then fetches an Open Food Facts product's photo for it (change 0024). */
    private fun openSheet(food: FoodItem) {
        photoJob?.cancel()
        update { copy(sheet = FoodSheet(food, FoodMath.DEFAULT_GRAMS.toString())) }
        if (food.origin != FoodOrigin.OpenFoodFacts) return
        photoJob = viewModelScope.launch {
            // Offline or no photo: the sheet stays as it is.
            val url = try {
                foodRepository.photoUrl(food)
            } catch (_: IOException) {
                null
            } ?: return@launch
            if (state.sheet?.food?.key == food.key) updateSheet { copy(photoUrl = url) }
        }
    }

    /** "Pick a food for this barcode": search again, and the food added next is linked to it. */
    private fun linkBarcode() {
        val code = (state.barcode as? BarcodeState.NotFound)?.code ?: return
        query.value = ""
        update { copy(linking = code, barcode = null, query = "") }
    }

    private fun searchOnline() {
        val terms = state.query.trim().takeIf { it.isNotEmpty() && !isBarcode(it) } ?: return
        onlineJob?.cancel()
        update { copy(online = OnlineState.Loading) }
        onlineJob = viewModelScope.launch {
            val next = when (val found = foodRepository.searchOnline(terms)) {
                is OnlineFoods.Found -> OnlineState.Found(found.foods)
                OnlineFoods.Unreachable -> OnlineState.Offline
            }
            update { copy(online = next) }
        }
    }

    private fun step(by: Int) = updateSheet {
        val next = ((grams ?: 0) + by).coerceIn(FoodMath.MIN_GRAMS, FoodMath.MAX_GRAMS)
        copy(gramsText = next.toString())
    }

    private fun add() {
        val sheet = state.sheet?.takeIf { it.isValid && !state.isAdding } ?: return
        val grams = sheet.grams ?: 0
        update { copy(isAdding = true) }
        val date = pastDay ?: state.date ?: LocalDate.now(clock)
        viewModelScope.launch {
            try {
                if (forMeal) {
                    state.linking?.let { foodRepository.linkBarcode(it, foodRepository.localFoodId(sheet.food)) }
                    mealNotices.postPicked(MealItem.of(sheet.food, grams.toDouble()))
                    update { copy(isAdding = false, sheet = null, linking = null) }
                    sendEvent(AddFoodEvent.PickedForMeal)
                    return@launch
                }
                val undo = nutritionRepository.addFood(date, sheet.food, grams.toDouble())
                state.linking?.let { code -> undo.foodId?.let { foodRepository.linkBarcode(code, it) } }
                if (fromNutrition) notices.post(undo)
                update { copy(isAdding = false, sheet = null, linking = null) }
                sendEvent(AddFoodEvent.Added(undo))
            } catch (_: SQLiteException) {
                update { copy(isAdding = false) }
                sendEvent(AddFoodEvent.ShowAddFailed)
            } catch (_: IOException) {
                update { copy(isAdding = false) }
                sendEvent(AddFoodEvent.ShowAddFailed)
            }
        }
    }

    private inline fun updateSheet(transform: FoodSheet.() -> FoodSheet) {
        val sheet = state.sheet ?: return
        update { copy(sheet = sheet.transform()) }
    }

    private inline fun update(transform: AddFoodState.() -> AddFoodState) {
        mutableStateFlow.value = state.transform()
    }

    companion object {
        /** The route's argument name (see `AddFoodRoute`). */
        const val FROM_NUTRITION = "fromNutrition"

        /** The route's date argument (see `AddFoodRoute`). */
        const val DATE = "date"

        /** The route's argument for the meal editor (see `AddFoodRoute`). */
        const val FOR_MEAL = "forMeal"
        private const val GRAMS_DIGITS = 4
        private const val BARCODE_SETTLE_MS = 400L
        private val BARCODE = Regex("\\d{8,14}")

        /** 8 to 14 digits with a valid GS1 check digit (EAN-8, UPC-A, EAN-13, ITF-14). */
        fun isBarcode(text: String): Boolean {
            if (!BARCODE.matches(text)) return false
            val digits = text.map { it - '0' }
            val sum = digits.dropLast(1).reversed().withIndex()
                .sumOf { (i, d) -> if (i % 2 == 0) d * GS1_ODD_WEIGHT else d }
            return (GS1_MODULUS - sum % GS1_MODULUS) % GS1_MODULUS == digits.last()
        }

        private const val GS1_ODD_WEIGHT = 3
        private const val GS1_MODULUS = 10
    }
}

data class AddFoodState(
    val query: String = "",
    val tracking: NutritionTracking = NutritionTracking.Blocks,
    val sizes: BlockSizes = BlockSizes.DEFAULT,
    val date: LocalDate? = null,
    /** Whether Add food adds to a past day, so its button names the day (TOM-152). */
    val isPastDay: Boolean = false,
    /** Whether the food goes to the meal being edited, so the button says so (TOM-117). */
    val isForMeal: Boolean = false,
    val sheet: FoodSheet? = null,
    val isAdding: Boolean = false,
    val source: FoodSourceFilter = FoodSourceFilter.All,
    /** A typed or scanned barcode being looked up, or what the lookup found (change 0019). */
    val barcode: BarcodeState? = null,
    /** A barcode the next added food will be linked to. */
    val linking: String? = null,
    /** Open Food Facts' online search for the typed words; null until asked. */
    val online: OnlineState? = null,
)

sealed interface BarcodeState {
    val code: String

    data class Looking(override val code: String) : BarcodeState
    data class NotFound(override val code: String) : BarcodeState

    /** Open Food Facts couldn't be reached: never shown as "not found". */
    data class Offline(override val code: String) : BarcodeState
}

sealed interface OnlineState {
    data object Loading : OnlineState
    data class Found(val foods: List<FoodItem>) : OnlineState
    data object Offline : OnlineState
}

/** The selected food sheet: the food and the grams as typed. */
data class FoodSheet(
    val food: FoodItem,
    val gramsText: String,
    /** The product's photo (change 0024); null until fetched, and for foods without one. */
    val photoUrl: String? = null,
) {
    val grams: Int? get() = gramsText.toIntOrNull()
    val isValid: Boolean get() = FoodMath.isValid(grams)
    val isChanged: Boolean get() = gramsText != FoodMath.DEFAULT_GRAMS.toString()
    val canDecrease: Boolean get() = (grams ?: 0) > FoodMath.STEP_GRAMS
    val canIncrease: Boolean get() = (grams ?: 0) < FoodMath.MAX_GRAMS - FoodMath.STEP_GRAMS + 1
    val kcal: Double get() = FoodMath.kcal(food, (grams ?: 0).toDouble())
    val macros: MacroGrams get() = FoodMath.macros(food, (grams ?: 0).toDouble())
}

/** A block shortcut: [blocks] of the food's main macro, which [grams] of it hold. */
data class FoodShortcut(val blocks: Double, val grams: Int)

/** The main macro and its shortcuts, or null when the food has almost none of any macro. */
data class FoodBlocks(val macro: Macro, val gramsPerBlock: Int, val shortcuts: List<FoodShortcut>)

fun FoodItem.blocks(sizes: BlockSizes): FoodBlocks? {
    val macro = FoodMath.mainMacro(this, sizes) ?: return null
    return FoodMath.gramsFor(this, macro, 1.0, sizes)?.let { perBlock ->
        val shortcuts = FoodMath.SHORTCUT_BLOCKS.mapNotNull { blocks ->
            FoodMath.gramsFor(this, macro, blocks, sizes)
                ?.takeIf { FoodMath.isValid(it) }
                ?.let { FoodShortcut(blocks, it) }
        }
        FoodBlocks(macro, perBlock, shortcuts)
    }
}

sealed interface AddFoodEvent {
    data class Added(val undo: FoodLogUndo) : AddFoodEvent
    data object PickedForMeal : AddFoodEvent
    data object ShowAddFailed : AddFoodEvent
    data object OpenScanner : AddFoodEvent
}

sealed interface AddFoodAction {
    data class QueryChange(val text: String) : AddFoodAction
    data class LanguageKnown(val croatian: Boolean) : AddFoodAction
    data object Retry : AddFoodAction
    data class Pick(val food: FoodItem) : AddFoodAction
    data object SheetDismiss : AddFoodAction
    data class GramsChange(val text: String) : AddFoodAction
    data object Minus : AddFoodAction
    data object Plus : AddFoodAction
    data class Shortcut(val grams: Int) : AddFoodAction
    data object Add : AddFoodAction
    data class SourceChange(val source: FoodSourceFilter) : AddFoodAction
    data object Scan : AddFoodAction
    data class Scanned(val code: String) : AddFoodAction
    data object BarcodeRetry : AddFoodAction
    data object LinkBarcode : AddFoodAction
    data object CancelLinking : AddFoodAction
    data object SearchOnline : AddFoodAction

    sealed interface Internal : AddFoodAction {
        data class TrackingLoaded(val tracking: NutritionTracking) : Internal
        data class SizesLoaded(val sizes: BlockSizes, val date: LocalDate) : Internal
    }
}
