package dev.tomislavmiksik.peak.ui.food

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.FoodMath
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.repository.FoodRepository
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Add food (TOM-116): search the foods, pick one, choose grams and add it to today. */
@HiltViewModel
class AddFoodViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val foodRepository: FoodRepository,
    private val nutritionRepository: NutritionRepository,
    preferences: PeakPreferencesDataSource,
    private val notices: AddedFoodNotices,
    private val clock: Clock,
) : BaseViewModel<AddFoodState, AddFoodEvent, AddFoodAction>(initialState = AddFoodState()) {

    /** Whether Add food was opened from Nutrition today, which then shows the "Added" snackbar. */
    private val fromNutrition: Boolean = savedStateHandle.get<Boolean>(FROM_NUTRITION) ?: false

    private val query = MutableStateFlow("")
    private val croatian = MutableStateFlow<Boolean?>(null)
    private val retries = MutableStateFlow(0)

    /** The foods for the typed text, paged; waits for the screen to say which language it shows. */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val results: Flow<PagingData<FoodItem>> = combine(
        query.debounce(SEARCH_DEBOUNCE_MS).distinctUntilChanged(),
        croatian.filterNotNull(),
        retries,
    ) { text, inCroatian, _ -> text to inCroatian }
        .flatMapLatest { (text, inCroatian) -> foodRepository.search(text, inCroatian) }
        .cachedIn(viewModelScope)

    init {
        preferences.trackingFlow
            .onEach { trySendAction(AddFoodAction.Internal.TrackingLoaded(it)) }
            .launchIn(viewModelScope)
        // Today's block sizes, for "1 P = 111 g" and the shortcuts; the regimen's defaults until read.
        nutritionRepository.today
            .onEach { day ->
                day.targets?.let { trySendAction(AddFoodAction.Internal.SizesLoaded(it.sizes, day.date)) }
            }
            .catch { e -> if (e !is SQLiteException && e !is IOException) throw e }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: AddFoodAction) {
        when (action) {
            is AddFoodAction.QueryChange -> {
                query.value = action.text
                update { copy(query = action.text) }
            }
            is AddFoodAction.LanguageKnown -> croatian.value = action.croatian
            AddFoodAction.Retry -> retries.value += 1
            is AddFoodAction.Pick -> update {
                copy(sheet = FoodSheet(action.food, FoodMath.DEFAULT_GRAMS.toString()))
            }
            AddFoodAction.SheetDismiss -> update { copy(sheet = null) }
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

    private fun step(by: Int) = updateSheet {
        val next = ((grams ?: 0) + by).coerceIn(FoodMath.MIN_GRAMS, FoodMath.MAX_GRAMS)
        copy(gramsText = next.toString())
    }

    private fun add() {
        val sheet = state.sheet?.takeIf { it.isValid && !state.isAdding } ?: return
        val grams = sheet.grams ?: 0
        update { copy(isAdding = true) }
        val date = state.date ?: LocalDate.now(clock)
        viewModelScope.launch {
            try {
                val undo = nutritionRepository.addFood(date, sheet.food, grams.toDouble())
                if (fromNutrition) notices.post(undo)
                update { copy(isAdding = false, sheet = null) }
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
        private const val SEARCH_DEBOUNCE_MS = 150L
        private const val GRAMS_DIGITS = 4
    }
}

data class AddFoodState(
    val query: String = "",
    val tracking: NutritionTracking = NutritionTracking.Blocks,
    val sizes: BlockSizes = BlockSizes.DEFAULT,
    val date: LocalDate? = null,
    val sheet: FoodSheet? = null,
    val isAdding: Boolean = false,
)

/** The selected food sheet: the food and the grams as typed. */
data class FoodSheet(
    val food: FoodItem,
    val gramsText: String,
) {
    val grams: Int? get() = gramsText.toIntOrNull()
    val isValid: Boolean get() = FoodMath.isValid(grams)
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
    data object ShowAddFailed : AddFoodEvent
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

    sealed interface Internal : AddFoodAction {
        data class TrackingLoaded(val tracking: NutritionTracking) : Internal
        data class SizesLoaded(val sizes: BlockSizes, val date: LocalDate) : Internal
    }
}
