package dev.tomislavmiksik.peak.ui.nutrition

import android.database.sqlite.SQLiteException
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.KcalFormat
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.ButtonUndo
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealLogUndo
import dev.tomislavmiksik.peak.core.domain.model.NutritionDay
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.SavedMealRepository
import dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.food.AddedFoodNotices
import dev.tomislavmiksik.peak.ui.meals.MealNotices
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@Suppress("LongParameterList") // Three repositories and what other screens hand back.
@HiltViewModel
class NutritionViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val regimenRepository: RegimenRepository,
    savedMeals: SavedMealRepository,
    preferences: PeakPreferencesDataSource,
    private val clock: Clock,
    private val addedFoods: AddedFoodNotices,
    private val mealNotices: MealNotices,
) : BaseViewModel<NutritionState, NutritionEvent, NutritionAction>(
    initialState = LocalDate.now(clock).let { NutritionState(date = it, today = it) },
) {
    private var loadJob: Job? = null

    /** The day picked in the date switcher (TOM-152); null follows today, across midnight too. */
    private val selected = MutableStateFlow<LocalDate?>(null)

    init {
        load()
        // Day type names for the chip and its sheet, and the last meal time (TOM-118).
        combine(regimenRepository.dayTargets, regimenRepository.lastMealTime) { targets, lastMeal ->
            NutritionAction.Internal.RegimenLoaded(targets.map { DayTypeOption(it.dayTypeId, it.name) }, lastMeal)
        }
            .onEach(::trySendAction)
            .catch { e -> if (e !is SQLiteException && e !is IOException) throw e }
            .launchIn(viewModelScope)
        // The calendar's filled days: any day with something logged (TOM-152).
        repository.loggedDates
            .onEach { trySendAction(NutritionAction.Internal.LoggedDaysLoaded(it)) }
            .catch { e -> if (e !is SQLiteException && e !is IOException) throw e }
            .launchIn(viewModelScope)
        // Quick log's meals (TOM-117); a failed read leaves them null, never "Save meals you eat often".
        savedMeals.meals
            .onEach { trySendAction(NutritionAction.Internal.MealsLoaded(it)) }
            .catch { e -> if (e !is SQLiteException && e !is IOException) throw e }
            .launchIn(viewModelScope)
        // Blocks, or grams and kcal (TOM-137); the data source falls back to Blocks on a failed read.
        preferences.trackingFlow
            .onEach { trySendAction(NutritionAction.Internal.TrackingLoaded(it)) }
            .launchIn(viewModelScope)
        // A food added on Add food (TOM-116): "Added: …" with Undo once today is back on screen.
        addedFoods.pending
            .filterNotNull()
            .onEach { undo ->
                addedFoods.consume(undo)
                sendEvent(NutritionEvent.ShowFoodAdded(undo))
            }
            .launchIn(viewModelScope)
        // A meal logged on Saved meals (TOM-117), the same way.
        mealNotices.logged
            .filterNotNull()
            .onEach { undo ->
                mealNotices.consumeLogged(undo)
                sendEvent(NutritionEvent.ShowMealLogged(undo))
            }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: NutritionAction) {
        when (action) {
            is NutritionAction.Adjust -> adjust(action.macro, action.blocks)
            is NutritionAction.Undo -> write { repository.undo(action.undo) }
            is NutritionAction.RemoveFood -> write {
                repository.removeFood(action.entryId)?.let { sendEvent(NutritionEvent.ShowFoodRemoved(it)) }
            }
            is NutritionAction.UndoAddFood -> write { repository.undoAddFood(action.undo) }
            is NutritionAction.UndoRemoveFood -> write { repository.restoreFood(action.undo) }
            is NutritionAction.LogMeal -> logMeal(action.meal)
            is NutritionAction.UndoLogMeal -> write { repository.undoLogMeal(action.undo) }
            NutritionAction.AllMealsClick -> sendEvent(NutritionEvent.OpenSavedMeals(selected.value))
            NutritionAction.DayChipClick -> update { copy(isPickingDayType = true) }
            NutritionAction.DayTypePickerDismiss -> update { copy(isPickingDayType = false) }
            is NutritionAction.PickDayType -> pickDayType(action.dayTypeId)
            NutritionAction.EditRegimenClick -> {
                update { copy(isPickingDayType = false) }
                sendEvent(NutritionEvent.OpenMyRegimen)
            }

            is NutritionAction.Internal.RegimenLoaded -> update {
                copy(dayTypes = action.dayTypes, lastMeal = action.lastMeal)
            }
            is NutritionAction.Internal.MealsLoaded -> update { copy(meals = action.meals) }
            is NutritionAction.Internal.TrackingLoaded -> update { copy(tracking = action.tracking) }
            NutritionAction.AddFoodClick -> sendEvent(NutritionEvent.OpenAddFood(selected.value))
            NutritionAction.Retry -> load()
            is NutritionAction.SelectDate -> selectDate(action.date)
            is NutritionAction.Internal.DayLoaded -> dayLoaded(action.day)
            is NutritionAction.Internal.LoggedDaysLoaded -> update { copy(loggedDays = action.dates) }

            NutritionAction.Internal.LoadFailed -> update { copy(content = NutritionContent.Error) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun load() {
        loadJob?.cancel()
        update { copy(content = NutritionContent.Loading) }
        loadJob = selected
            .flatMapLatest { date -> if (date == null) repository.today else repository.day(date) }
            .onEach { trySendAction(NutritionAction.Internal.DayLoaded(it)) }
            // A failed read is an error with Retry, never zero blocks.
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                trySendAction(NutritionAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
    }

    /** Shows [date], never after today; today itself follows the clock again. */
    private fun selectDate(date: LocalDate) {
        val today = LocalDate.now(clock)
        val day = date.coerceAtMost(today)
        if (day == state.date && today == state.today) return
        selected.value = day.takeIf { it < today }
        update { copy(date = day, today = today, content = NutritionContent.Loading, isPickingDayType = false) }
    }

    /** A read of the day on screen; one still queued from the day before a switch is dropped. */
    private fun dayLoaded(day: NutritionDay) {
        val today = LocalDate.now(clock)
        val expected = selected.value
        if (expected != null && day.date != expected) return
        if (expected == null && day.date < today) return
        update { copy(date = day.date, today = maxOf(today, day.date), content = day.toContent(clock)) }
    }

    private fun adjust(macro: Macro, blocks: Double) {
        val date = state.date
        val gramsPerBlock = (state.content as? NutritionContent.Loaded)
            ?.rows?.firstOrNull { it.macro == macro }?.gramsPerBlock ?: 0
        write {
            val undo = repository.adjustButtons(date, macro, blocks)
            if (undo != null) sendEvent(NutritionEvent.ShowLogged(macro, blocks, blocks * gramsPerBlock, undo))
        }
    }

    private fun logMeal(meal: Meal) {
        val date = state.date
        write { repository.logMeal(date, meal)?.let { sendEvent(NutritionEvent.ShowMealLogged(it)) } }
    }

    /** The chosen day's type from the sheet; logs stay, the targets become the picked type's. */
    private fun pickDayType(dayTypeId: String) {
        update { copy(isPickingDayType = false) }
        val loaded = state.content as? NutritionContent.Loaded ?: return
        if (loaded.dayTypeId == dayTypeId) return
        val date = state.date
        write { repository.setDayType(date, dayTypeId) }
    }

    /** Runs a write; a failed one shows an error snackbar and leaves the counts as they were. */
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (_: SQLiteException) {
                sendEvent(NutritionEvent.ShowWriteFailed)
            } catch (_: IOException) {
                sendEvent(NutritionEvent.ShowWriteFailed)
            }
        }
    }

    private inline fun update(transform: NutritionState.() -> NutritionState) {
        mutableStateFlow.value = state.transform()
    }
}

private fun NutritionDay.toContent(clock: Clock): NutritionContent {
    val targets = targets ?: return NutritionContent.NoTarget
    return NutritionContent.Loaded(
        dayKind = when (dayTypeId) {
            BuiltInDayType.Training.id -> DayKind.Training
            BuiltInDayType.Rest.id -> DayKind.Rest
            else -> DayKind.Other
        },
        dayTypeId = dayTypeId,
        movedFrom = movedFrom,
        rows = Macro.entries.map { macro ->
            val perBlock = targets.gramsPerBlock(macro)
            MacroRow(
                macro = macro,
                eaten = BlockCalculator.toBlocks(eaten[macro], perBlock) ?: 0.0,
                eatenGrams = eaten[macro],
                target = targets[macro],
                gramsPerBlock = perBlock,
                canRemove = (buttons?.grams?.get(macro) ?: 0.0) > 0.0,
            )
        },
        eatenKcal = KcalFormat.whole(eatenKcal),
        targetKcal = targets.blocksKcal,
        macrosTargetKcal = targets.macrosKcal,
        proteinGrams = eaten.protein,
        logged = buttons?.let { entry ->
            LoggedButtons(
                blocks = Macro.entries.associateWith { macro ->
                    BlockCalculator.toBlocks(entry.grams[macro], targets.gramsPerBlock(macro)) ?: 0.0
                },
                grams = Macro.entries.associateWith { entry.grams[it] },
                at = entry.changedAt.atZone(clock.zone).toLocalTime(),
            )
        },
        foods = foods.map { food ->
            LoggedFoodRow(
                entryId = food.entryId,
                name = food.name,
                nameHr = food.nameHr,
                grams = food.grams,
                at = food.at.atZone(clock.zone).toLocalTime(),
                blocks = Macro.entries.associateWith { macro ->
                    BlockCalculator.toBlocks(food.macros[macro], targets.gramsPerBlock(macro)) ?: 0.0
                },
                macroGrams = Macro.entries.associateWith { food.macros[it] },
            )
        },
    )
}

data class NutritionState(
    val date: LocalDate,
    val content: NutritionContent = NutritionContent.Loading,
    val dayTypes: List<DayTypeOption> = emptyList(),
    val lastMeal: LocalTime? = null,
    val isPickingDayType: Boolean = false,
    val tracking: NutritionTracking = NutritionTracking.Blocks,
    /** Today's date, where the date switcher stops (TOM-152). */
    val today: LocalDate = date,
    /** Days with anything logged, filled in the calendar. */
    val loggedDays: Set<LocalDate> = emptySet(),
    /** Every saved meal (TOM-117); null until read, or when they couldn't be. */
    val meals: List<Meal>? = null,
) {
    /** Quick log's meals: those for the day's type, or all of them on a custom one. */
    val quickMeals: List<Meal>?
        get() = when ((content as? NutritionContent.Loaded)?.dayKind) {
            DayKind.Training -> meals?.filter { it.onTraining }
            DayKind.Rest -> meals?.filter { it.onRest }
            else -> meals
        }

    /** Whether the chosen day is today: past days drop "today" from the titles. */
    val isToday: Boolean get() = date >= today

    /** The person's name for today's custom day type; null for Training and Rest. */
    val customDayName: String?
        get() = (content as? NutritionContent.Loaded)?.dayTypeId
            ?.let { id -> dayTypes.firstOrNull { it.id == id }?.name }
}

/** A day type in the "Today is…" sheet. [name] is null for Training and Rest (named from strings). */
data class DayTypeOption(val id: String, val name: String?)

sealed interface NutritionContent {
    data object Loading : NutritionContent
    data object Error : NutritionContent

    /** No day type saved yet, so there's nothing to count against. */
    data object NoTarget : NutritionContent

    data class Loaded(
        val dayKind: DayKind,
        val dayTypeId: String?,
        val movedFrom: DayOfWeek?,
        val rows: List<MacroRow>,
        val eatenKcal: Int,
        /** Blocks' target: the blocks' kcal. */
        val targetKcal: Int,
        val proteinGrams: Double,
        val logged: LoggedButtons?,
        /** Calories and macros' target: the day type's saved kcal, else the blocks' (TOM-121). */
        val macrosTargetKcal: Int = targetKcal,
        val foods: List<LoggedFoodRow> = emptyList(),
    ) : NutritionContent
}

enum class DayKind { Training, Rest, Other }

/**
 * One macro on Blocks today (or Macros today). [eaten] is in blocks, [eatenGrams] the same in
 * grams. [canRemove] is false when the buttons have added none of it.
 */
data class MacroRow(
    val macro: Macro,
    val eaten: Double,
    val target: Int,
    val gramsPerBlock: Int,
    val canRemove: Boolean,
    val eatenGrams: Double = eaten * gramsPerBlock,
) {
    /** The day's target in grams: its blocks times the block size (TOM-137). */
    val targetGrams: Int get() = target * gramsPerBlock
}

/** The "Added with buttons" entry: blocks and grams per macro, and the time of its last change. */
data class LoggedButtons(
    val blocks: Map<Macro, Double>,
    val at: LocalTime,
    val grams: Map<Macro, Double> = emptyMap(),
)

/** A food in Logged today (TOM-116): its names, exact grams, time, and its blocks and grams per macro. */
data class LoggedFoodRow(
    val entryId: Long,
    val name: String,
    val nameHr: String?,
    val grams: Double,
    val at: LocalTime,
    val blocks: Map<Macro, Double>,
    val macroGrams: Map<Macro, Double>,
) {
    fun displayName(croatian: Boolean): String = if (croatian) nameHr ?: name else name
}

sealed interface NutritionEvent {
    data class ShowFoodAdded(val undo: FoodLogUndo) : NutritionEvent
    data class ShowMealLogged(val undo: MealLogUndo) : NutritionEvent
    data class ShowFoodRemoved(val undo: FoodLogUndo) : NutritionEvent
    /** [blocks] and [grams] are negative for −. */
    data class ShowLogged(
        val macro: Macro,
        val blocks: Double,
        val grams: Double,
        val undo: ButtonUndo,
    ) : NutritionEvent
    data object ShowWriteFailed : NutritionEvent
    /** [date] is the past day to add to, or null for today. */
    data class OpenAddFood(val date: LocalDate?) : NutritionEvent
    /** [date] is the past day to log meals to, or null for today. */
    data class OpenSavedMeals(val date: LocalDate?) : NutritionEvent
    data object OpenMyRegimen : NutritionEvent
}

sealed interface NutritionAction {
    data class Adjust(val macro: Macro, val blocks: Double) : NutritionAction
    data class Undo(val undo: ButtonUndo) : NutritionAction
    data class RemoveFood(val entryId: Long) : NutritionAction
    data class UndoAddFood(val undo: FoodLogUndo) : NutritionAction
    data class UndoRemoveFood(val undo: FoodLogUndo) : NutritionAction
    data class LogMeal(val meal: Meal) : NutritionAction
    data class UndoLogMeal(val undo: MealLogUndo) : NutritionAction
    data object AllMealsClick : NutritionAction
    data object DayChipClick : NutritionAction
    data object DayTypePickerDismiss : NutritionAction
    data class PickDayType(val dayTypeId: String) : NutritionAction
    data object EditRegimenClick : NutritionAction
    data object AddFoodClick : NutritionAction
    data object Retry : NutritionAction
    data class SelectDate(val date: LocalDate) : NutritionAction

    sealed interface Internal : NutritionAction {
        data class DayLoaded(val day: NutritionDay) : Internal
        data object LoadFailed : Internal
        data class LoggedDaysLoaded(val dates: Set<LocalDate>) : Internal
        data class RegimenLoaded(val dayTypes: List<DayTypeOption>, val lastMeal: LocalTime?) : Internal
        data class MealsLoaded(val meals: List<Meal>) : Internal
        data class TrackingLoaded(val tracking: NutritionTracking) : Internal
    }
}
