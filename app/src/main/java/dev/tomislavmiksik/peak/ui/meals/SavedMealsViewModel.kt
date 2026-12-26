package dev.tomislavmiksik.peak.ui.meals

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.sum
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.core.domain.repository.SavedMealRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Saved meals (TOM-117): the list with its day type chips, logging a meal, and the meal editor. */
@HiltViewModel
class SavedMealsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val meals: SavedMealRepository,
    private val nutrition: NutritionRepository,
    preferences: PeakPreferencesDataSource,
    private val notices: MealNotices,
    private val clock: Clock,
) : BaseViewModel<SavedMealsState, SavedMealsEvent, SavedMealsAction>(initialState = SavedMealsState()) {

    /** The past day Nutrition shows; null logs to today. */
    private val pastDay: LocalDate? = savedStateHandle.get<String>(DATE)?.let(LocalDate::parse)

    private var loadJob: Job? = null

    init {
        update { copy(pastDay = this@SavedMealsViewModel.pastDay) }
        load()
        preferences.trackingFlow
            .onEach { trySendAction(SavedMealsAction.Internal.TrackingLoaded(it)) }
            .launchIn(viewModelScope)
        // The day's block sizes, as Add food reads them; the defaults until then.
        (pastDay?.let(nutrition::day) ?: nutrition.today)
            .onEach { day -> day.targets?.let { trySendAction(SavedMealsAction.Internal.SizesLoaded(it.sizes)) } }
            .catch { e -> if (e !is SQLiteException && e !is IOException) throw e }
            .launchIn(viewModelScope)
        // A food picked on Add food, opened from the editor.
        notices.picked
            .filterNotNull()
            .onEach { item ->
                notices.consumePicked(item)
                trySendAction(SavedMealsAction.Internal.FoodPicked(item))
            }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: SavedMealsAction) {
        when (action) {
            SavedMealsAction.Retry -> load()
            is SavedMealsAction.FilterChange -> update { copy(filter = action.filter) }
            is SavedMealsAction.Log -> log(action.meal)
            SavedMealsAction.NewMeal -> update { copy(editor = MealEditor()) }
            is SavedMealsAction.Edit -> update { copy(editor = action.meal.toEditor()) }
            is SavedMealsAction.Editor -> handleEditor(action)
            is SavedMealsAction.Internal.MealsLoaded -> update {
                copy(content = SavedMealsContent.Loaded(action.meals))
            }
            SavedMealsAction.Internal.LoadFailed -> update { copy(content = SavedMealsContent.Error) }
            is SavedMealsAction.Internal.TrackingLoaded -> update { copy(tracking = action.tracking) }
            is SavedMealsAction.Internal.SizesLoaded -> update { copy(sizes = action.sizes) }
            // Without an editor (Android stopped the app while Add food was open) it starts a new meal.
            is SavedMealsAction.Internal.FoodPicked -> update {
                val editor = editor ?: MealEditor()
                copy(editor = editor.copy(items = editor.items + action.item))
            }
        }
    }

    private fun handleEditor(action: SavedMealsAction.Editor) {
        when (action) {
            is SavedMealsAction.Editor.NameChange -> updateEditor { copy(name = action.text.take(NAME_LENGTH)) }
            is SavedMealsAction.Editor.SlotChange -> updateEditor { copy(slot = action.text.take(SLOT_LENGTH)) }
            SavedMealsAction.Editor.ToggleTraining -> updateEditor { copy(onTraining = !onTraining) }
            SavedMealsAction.Editor.ToggleRest -> updateEditor { copy(onRest = !onRest) }
            SavedMealsAction.Editor.AddFood -> sendEvent(SavedMealsEvent.OpenAddFood)
            is SavedMealsAction.Editor.GramsChange -> updateEditor {
                copy(
                    items = items.mapIndexed { index, item ->
                        if (index == action.index) item.withGrams(action.grams.toDouble()) else item
                    },
                )
            }
            is SavedMealsAction.Editor.Remove -> updateEditor {
                copy(items = items.filterIndexed { index, _ -> index != action.index })
            }
            SavedMealsAction.Editor.Cancel -> if (state.editor?.isBusy == false) update { copy(editor = null) }
            SavedMealsAction.Editor.Save -> save()
            SavedMealsAction.Editor.DeleteClick -> updateEditor { copy(isConfirmingDelete = true) }
            SavedMealsAction.Editor.DeleteCancel -> updateEditor { copy(isConfirmingDelete = false) }
            SavedMealsAction.Editor.DeleteConfirm -> delete()
        }
    }

    private fun load() {
        loadJob?.cancel()
        update { copy(content = SavedMealsContent.Loading) }
        loadJob = meals.meals
            .onEach { trySendAction(SavedMealsAction.Internal.MealsLoaded(it)) }
            // A failed read is an error with Retry, never "No saved meals yet".
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                trySendAction(SavedMealsAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
    }

    /** Logs [meal] to Nutrition's day and goes back there; a second tap meanwhile does nothing. */
    private fun log(meal: Meal) {
        if (state.isLogging) return
        update { copy(isLogging = true) }
        write(
            onFailed = {
                update { copy(isLogging = false) }
                sendEvent(SavedMealsEvent.ShowLogFailed)
            },
        ) {
            val undo = nutrition.logMeal(pastDay ?: LocalDate.now(clock), meal)
            if (undo == null) {
                update { copy(isLogging = false) }
            } else {
                notices.postLogged(undo)
                sendEvent(SavedMealsEvent.Logged)
            }
        }
    }

    private fun save() {
        val editor = state.editor?.takeIf { it.canSave } ?: return
        updateEditor { copy(isBusy = true, hasFailed = false) }
        write(onFailed = ::editorFailed) {
            meals.save(editor.toMeal())
            update { copy(editor = null) }
        }
    }

    private fun delete() {
        val editor = state.editor?.takeIf { !it.isNew && !it.isBusy } ?: return
        updateEditor { copy(isBusy = true, hasFailed = false, isConfirmingDelete = false) }
        write(onFailed = ::editorFailed) {
            meals.delete(editor.id)
            update { copy(editor = null) }
        }
    }

    private fun editorFailed() = updateEditor { copy(isBusy = false, hasFailed = true) }

    private fun write(onFailed: () -> Unit, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (_: SQLiteException) {
                onFailed()
            } catch (_: IOException) {
                onFailed()
            }
        }
    }

    private inline fun updateEditor(transform: MealEditor.() -> MealEditor) {
        val editor = state.editor ?: return
        update { copy(editor = editor.transform()) }
    }

    private inline fun update(transform: SavedMealsState.() -> SavedMealsState) {
        mutableStateFlow.value = state.transform()
    }

    companion object {
        /** The route's date argument (see `SavedMealsRoute`). */
        const val DATE = "date"
        const val NAME_LENGTH = 60
        const val SLOT_LENGTH = 30
    }
}

data class SavedMealsState(
    val content: SavedMealsContent = SavedMealsContent.Loading,
    val filter: MealFilter = MealFilter.All,
    val tracking: NutritionTracking = NutritionTracking.Blocks,
    val sizes: BlockSizes = BlockSizes.DEFAULT,
    /** The past day Log logs to, named under the title; null for today. */
    val pastDay: LocalDate? = null,
    val isLogging: Boolean = false,
    val editor: MealEditor? = null,
)

sealed interface SavedMealsContent {
    data object Loading : SavedMealsContent
    data object Error : SavedMealsContent
    data class Loaded(val meals: List<Meal>) : SavedMealsContent
}

/** The day type chips. */
enum class MealFilter {
    All,
    Training,
    Rest,
    ;

    fun matches(meal: Meal): Boolean = when (this) {
        All -> true
        Training -> meal.onTraining
        Rest -> meal.onRest
    }
}

/** The meal editor's draft; nothing is stored before Save. [id] is 0 for a new meal. */
data class MealEditor(
    val id: Long = 0,
    val name: String = "",
    val slot: String = "",
    val onTraining: Boolean = true,
    val onRest: Boolean = true,
    val items: List<MealItem> = emptyList(),
    val isConfirmingDelete: Boolean = false,
    /** While Save or Delete writes. */
    val isBusy: Boolean = false,
    val hasFailed: Boolean = false,
    /** The meal it opened with; null for a new one. */
    val original: Meal? = null,
) {
    val isNew: Boolean get() = id == 0L
    val canSave: Boolean get() = name.isNotBlank() && items.isNotEmpty() && !isBusy
    val isChanged: Boolean
        get() = (original?.toEditor() ?: MealEditor()).let {
            name != it.name || slot != it.slot || onTraining != it.onTraining || onRest != it.onRest ||
                items.map { item -> item.food to item.grams } != it.items.map { item -> item.food to item.grams }
        }
    val kcal: Double get() = items.sumOf { it.kcal }
    val macros: MacroGrams get() = items.map { it.macros }.sum()

    fun toMeal() = Meal(id, name.trim(), slot.trim().ifEmpty { null }, onTraining, onRest, items)
}

private fun Meal.toEditor() = MealEditor(id, name, slot.orEmpty(), onTraining, onRest, items, original = this)

sealed interface SavedMealsEvent {
    data object Logged : SavedMealsEvent
    data object ShowLogFailed : SavedMealsEvent
    data object OpenAddFood : SavedMealsEvent
}

sealed interface SavedMealsAction {
    data object Retry : SavedMealsAction
    data class FilterChange(val filter: MealFilter) : SavedMealsAction
    data class Log(val meal: Meal) : SavedMealsAction
    data object NewMeal : SavedMealsAction
    data class Edit(val meal: Meal) : SavedMealsAction

    sealed interface Editor : SavedMealsAction {
        data class NameChange(val text: String) : Editor
        data class SlotChange(val text: String) : Editor
        data object ToggleTraining : Editor
        data object ToggleRest : Editor
        data object AddFood : Editor
        data class GramsChange(val index: Int, val grams: Int) : Editor
        data class Remove(val index: Int) : Editor
        data object Cancel : Editor
        data object Save : Editor
        data object DeleteClick : Editor
        data object DeleteConfirm : Editor
        data object DeleteCancel : Editor
    }

    sealed interface Internal : SavedMealsAction {
        data class MealsLoaded(val meals: List<Meal>) : Internal
        data object LoadFailed : Internal
        data class TrackingLoaded(val tracking: NutritionTracking) : Internal
        data class SizesLoaded(val sizes: BlockSizes) : Internal
        data class FoodPicked(val item: MealItem) : Internal
    }
}
