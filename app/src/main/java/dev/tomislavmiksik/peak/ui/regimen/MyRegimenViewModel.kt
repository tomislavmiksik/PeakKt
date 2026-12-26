package dev.tomislavmiksik.peak.ui.regimen

import android.database.sqlite.SQLiteException
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.DayTypePlanner
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/** My regimen: block sizes, day types, the week's schedule and the last meal time (TOM-105, TOM-118). */
@HiltViewModel
class MyRegimenViewModel @Inject constructor(
    private val repository: RegimenRepository,
    preferences: PeakPreferencesDataSource,
) : BaseViewModel<MyRegimenState, MyRegimenEvent, MyRegimenAction>(initialState = MyRegimenState()) {

    init {
        combine(
            repository.blockSizes,
            repository.dayTargets,
            repository.schedule,
            repository.lastMealTime,
        ) { sizes, targets, schedule, lastMeal -> Stored(sizes, targets, schedule, lastMeal) }
            .onEach { trySendAction(MyRegimenAction.Internal.Loaded(it)) }
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                trySendAction(MyRegimenAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
        // Blocks, or grams on the day type cards (TOM-137); falls back to Blocks on a failed read.
        preferences.trackingFlow
            .onEach { trySendAction(MyRegimenAction.Internal.TrackingLoaded(it)) }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: MyRegimenAction) {
        when (action) {
            is MyRegimenAction.Internal.Loaded -> onLoaded(action.stored)
            MyRegimenAction.Internal.LoadFailed -> update { copy(isError = true) }
            is MyRegimenAction.Internal.TrackingLoaded -> update { copy(tracking = action.tracking) }
            is MyRegimenAction.BlockSizeChanged -> changeBlockSize(action.macro, action.text)
            is MyRegimenAction.BlockSizeFocusLost -> commitBlockSize(action.macro)
            is MyRegimenAction.DayTypeClick -> openSheet(action.dayTypeId)
            MyRegimenAction.NewDayTypeClick -> openNewSheet()
            is MyRegimenAction.Sheet -> onSheet(action)
            is MyRegimenAction.ScheduleClick -> cycleSchedule(action.day)
            MyRegimenAction.LastMealClick -> update { copy(isPickingTime = true) }
            MyRegimenAction.TimePickerDismiss -> update { copy(isPickingTime = false) }
            is MyRegimenAction.TimePicked -> {
                update { copy(isPickingTime = false) }
                write { repository.setLastMealTime(action.time) }
            }
        }
    }

    private fun onLoaded(stored: Stored) {
        update {
            copy(
                isLoading = false,
                isError = false,
                stored = stored,
                // Fields being edited keep their text; the others show what's saved.
                sizeInputs = Macro.entries.associateWith { macro ->
                    sizeInputs[macro]?.takeIf { this.stored != null } ?: stored.sizes[macro].toString()
                },
            )
        }
    }

    private fun changeBlockSize(macro: Macro, text: String) {
        val digits = text.filter(Char::isDigit).take(MAX_SIZE_DIGITS)
        update { copy(sizeInputs = sizeInputs + (macro to digits)) }
    }

    /**
     * Leaving a field saves its size, so a value on the way to another (the "2" of "25") is
     * never saved. Text that isn't a size puts the saved one back. The screen leaves the field
     * before it closes, so the save can't be cancelled by the ViewModel going away.
     */
    private fun commitBlockSize(macro: Macro) {
        val sizes = state.stored?.sizes ?: return
        val grams = state.sizeInputs[macro]?.toIntOrNull()?.takeIf { it in BLOCK_GRAMS_RANGE }
        when {
            grams == null -> update { copy(sizeInputs = sizeInputs + (macro to sizes[macro].toString())) }
            grams != sizes[macro] -> write(NonCancellable) { repository.saveBlockSizes(sizes.with(macro, grams)) }
        }
    }

    private fun openSheet(dayTypeId: String) {
        val card = state.dayTypes.firstOrNull { it.id == dayTypeId } ?: return
        val blocks = card.blocks ?: NO_BLOCKS
        update {
            copy(
                sheet = DayTypeSheet(
                    id = card.id,
                    isNew = false,
                    name = card.name.orEmpty(),
                    blocks = blocks,
                    original = card,
                ),
            )
        }
    }

    private fun openNewSheet() = update {
        copy(
            sheet = DayTypeSheet(
                id = UUID.randomUUID().toString(),
                isNew = true,
                name = "",
                blocks = NO_BLOCKS,
                original = null,
            ),
        )
    }

    private fun onSheet(action: MyRegimenAction.Sheet) {
        val sheet = state.sheet ?: return
        when (action) {
            is MyRegimenAction.Sheet.NameChanged -> updateSheet { copy(name = action.name.take(MAX_NAME_LENGTH)) }
            is MyRegimenAction.Sheet.Adjust -> {
                val next = sheet.blocks[action.macro] + action.delta
                if (next in BLOCKS_RANGE) updateSheet { copy(blocks = blocks.with(action.macro, next)) }
            }

            MyRegimenAction.Sheet.Cancel -> update { copy(sheet = null) }
            MyRegimenAction.Sheet.Save -> saveSheet(sheet)
            MyRegimenAction.Sheet.DeleteClick -> if (!sheet.isBuiltIn) update { copy(isConfirmingDelete = true) }
            MyRegimenAction.Sheet.DeleteCancel -> update { copy(isConfirmingDelete = false) }
            MyRegimenAction.Sheet.DeleteConfirm -> {
                update { copy(sheet = null, isConfirmingDelete = false) }
                write { repository.deleteDayType(sheet.id) }
            }
        }
    }

    private fun saveSheet(sheet: DayTypeSheet) {
        if (state.nameError(sheet) != null) return
        val original = sheet.original
        // The calculator's inputs describe the old blocks; changed blocks were set by hand.
        val inputs = original?.inputs?.takeIf { original.blocks == sheet.blocks }
        val targets = DayTargets(
            dayTypeId = sheet.id,
            proteinBlocks = sheet.blocks.protein,
            carbBlocks = sheet.blocks.carb,
            fatBlocks = sheet.blocks.fat,
            inputs = inputs,
            name = sheet.name.trim().takeUnless { sheet.isBuiltIn },
        )
        update { copy(sheet = null) }
        write { repository.saveDayType(targets) }
    }

    /** Moves the weekday on to the next stored day type; the first change saves all seven days. */
    private fun cycleSchedule(day: DayOfWeek) {
        if (!state.canEditSchedule) return
        val ids = state.dayTypes.filter { it.blocks != null }.map { it.id }
        val schedule = state.schedule.associate { it.day to it.dayTypeId }
        val current = ids.indexOf(schedule[day])
        val next = ids[(current + 1) % ids.size]
        write { repository.saveSchedule(schedule + (day to next)) }
    }

    private fun write(context: CoroutineContext = EmptyCoroutineContext, block: suspend () -> Unit) {
        viewModelScope.launch(context) {
            try {
                block()
            } catch (_: SQLiteException) {
                sendEvent(MyRegimenEvent.ShowWriteFailed)
            } catch (_: IOException) {
                sendEvent(MyRegimenEvent.ShowWriteFailed)
            }
        }
    }

    private inline fun updateSheet(transform: DayTypeSheet.() -> DayTypeSheet) {
        val sheet = state.sheet ?: return
        update { copy(sheet = sheet.transform()) }
    }

    private inline fun update(transform: MyRegimenState.() -> MyRegimenState) {
        mutableStateFlow.value = state.transform()
    }

    companion object {
        val BLOCK_GRAMS_RANGE = 1..100
        val BLOCKS_RANGE = 0..30
        const val MAX_NAME_LENGTH = 24
        private const val MAX_SIZE_DIGITS = 3
    }
}

/** What's saved, as the repository gives it. */
data class Stored(
    val sizes: BlockSizes,
    val targets: List<DayTargets>,
    val schedule: Map<DayOfWeek, String>,
    val lastMeal: LocalTime?,
)

data class BlockCounts(val protein: Int, val carb: Int, val fat: Int) {
    operator fun get(macro: Macro): Int = when (macro) {
        Macro.Protein -> protein
        Macro.Carb -> carb
        Macro.Fat -> fat
    }

    fun with(macro: Macro, value: Int): BlockCounts = when (macro) {
        Macro.Protein -> copy(protein = value)
        Macro.Carb -> copy(carb = value)
        Macro.Fat -> copy(fat = value)
    }

    fun kcal(sizes: BlockSizes): Int = BlockCalculator.totalKcal(protein, carb, fat, sizes)

    /** These blocks as grams at [sizes], for Calories and macros (TOM-137). */
    fun grams(sizes: BlockSizes): BlockCounts =
        BlockCounts(protein * sizes.proteinGrams, carb * sizes.carbGrams, fat * sizes.fatGrams)
}

private val NO_BLOCKS = BlockCounts(0, 0, 0)

/**
 * A day type card. [name] is null for Training and Rest (the screen names them); [blocks] is null
 * for one not set yet (after onboarding's Manual). [grams] holds the same targets in grams.
 */
data class DayTypeCard(
    val id: String,
    val name: String?,
    val blocks: BlockCounts?,
    val kcal: Int?,
    val inputs: CalculatorInputs? = null,
    val grams: BlockCounts? = null,
) {
    val isBuiltIn: Boolean get() = BuiltInDayType.entries.any { it.id == id }
}

data class ScheduleCell(val day: DayOfWeek, val dayTypeId: String)

/** The Edit day type sheet's draft. [original] is the card it opened from; null for a new one. */
data class DayTypeSheet(
    val id: String,
    val isNew: Boolean,
    val name: String,
    val blocks: BlockCounts,
    val original: DayTypeCard?,
) {
    val isBuiltIn: Boolean get() = BuiltInDayType.entries.any { it.id == id }

    /** A type that is new or not set yet opened without a name and with 0 blocks. */
    val isChanged: Boolean
        get() = name != original?.name.orEmpty() || blocks != (original?.blocks ?: NO_BLOCKS)
}

sealed interface NameError {
    data object Empty : NameError

    /** Another day type has this name; [dayTypeId] names it on screen. */
    data class Taken(val dayTypeId: String, val name: String?) : NameError
}

data class MyRegimenState(
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val stored: Stored? = null,
    val sizeInputs: Map<Macro, String> = emptyMap(),
    val sheet: DayTypeSheet? = null,
    val isConfirmingDelete: Boolean = false,
    val isPickingTime: Boolean = false,
    val tracking: NutritionTracking = NutritionTracking.Blocks,
) {
    val sizes: BlockSizes get() = stored?.sizes ?: BlockSizes.DEFAULT

    fun sizeError(macro: Macro): Boolean =
        sizeInputs[macro]?.toIntOrNull()?.let { it in MyRegimenViewModel.BLOCK_GRAMS_RANGE } != true

    /** Training and Rest always, "Not set" until stored, then the person's own in their order. */
    val dayTypes: List<DayTypeCard>
        get() {
            val targets = stored?.targets.orEmpty()
            val builtIns = BuiltInDayType.entries.map { builtIn ->
                val target = targets.firstOrNull { it.dayTypeId == builtIn.id }
                target?.toCard(sizes) ?: DayTypeCard(builtIn.id, name = null, blocks = null, kcal = null)
            }
            val custom = targets.filterNot { it.isBuiltIn }.map { it.toCard(sizes) }
            return builtIns + custom
        }

    /** The saved schedule; without one, the plan the app uses (Training Mon, Wed, Fri, Sun). */
    val schedule: List<ScheduleCell>
        get() {
            val saved = stored?.schedule.orEmpty()
            return DayOfWeek.entries.map { day ->
                val id = saved[day] ?: when {
                    saved.isEmpty() && day in DayTypePlanner.DEFAULT_TRAINING_DAYS -> BuiltInDayType.Training.id
                    else -> BuiltInDayType.Rest.id
                }
                ScheduleCell(day, id)
            }
        }

    /** A weekday can only name a stored day type, so Training and Rest must be set first. */
    val canEditSchedule: Boolean
        get() = dayTypes.filter { it.isBuiltIn }.all { it.blocks != null }

    val lastMeal: LocalTime? get() = stored?.lastMeal

    fun nameError(sheet: DayTypeSheet): NameError? {
        val name = sheet.name.trim()
        val taken = dayTypes.firstOrNull { card ->
            card.id != sheet.id && card.reservedNames().any { it.equals(name, ignoreCase = true) }
        }
        return when {
            sheet.isBuiltIn -> null
            name.isEmpty() -> NameError.Empty
            else -> taken?.let { NameError.Taken(it.id, it.name) }
        }
    }
}

/**
 * A built-in type's names, with and without "day", in English and Croatian (TOM-138), so
 * "Rest" or "Odmor" can't be added twice whichever language Peak is in.
 */
private fun DayTypeCard.reservedNames(): List<String> = when (id) {
    BuiltInDayType.Training.id -> listOf("Training", "Training day", "Trening", "Dan treninga")
    BuiltInDayType.Rest.id -> listOf("Rest", "Rest day", "Odmor", "Dan odmora")
    else -> listOfNotNull(name)
}

private fun DayTargets.toCard(sizes: BlockSizes): DayTypeCard {
    val blocks = BlockCounts(proteinBlocks, carbBlocks, fatBlocks)
    return DayTypeCard(dayTypeId, name, blocks, blocks.kcal(sizes), inputs, blocks.grams(sizes))
}

private operator fun BlockSizes.get(macro: Macro): Int = when (macro) {
    Macro.Protein -> proteinGrams
    Macro.Carb -> carbGrams
    Macro.Fat -> fatGrams
}

private fun BlockSizes.with(macro: Macro, grams: Int): BlockSizes = when (macro) {
    Macro.Protein -> copy(proteinGrams = grams)
    Macro.Carb -> copy(carbGrams = grams)
    Macro.Fat -> copy(fatGrams = grams)
}

sealed interface MyRegimenEvent {
    data object ShowWriteFailed : MyRegimenEvent
}

sealed interface MyRegimenAction {
    data class BlockSizeChanged(val macro: Macro, val text: String) : MyRegimenAction
    data class BlockSizeFocusLost(val macro: Macro) : MyRegimenAction
    data class DayTypeClick(val dayTypeId: String) : MyRegimenAction
    data object NewDayTypeClick : MyRegimenAction
    data class ScheduleClick(val day: DayOfWeek) : MyRegimenAction
    data object LastMealClick : MyRegimenAction
    data object TimePickerDismiss : MyRegimenAction
    data class TimePicked(val time: LocalTime) : MyRegimenAction

    sealed interface Sheet : MyRegimenAction {
        data class NameChanged(val name: String) : Sheet
        data class Adjust(val macro: Macro, val delta: Int) : Sheet
        data object Save : Sheet
        data object Cancel : Sheet
        data object DeleteClick : Sheet
        data object DeleteCancel : Sheet
        data object DeleteConfirm : Sheet
    }

    sealed interface Internal : MyRegimenAction {
        data class Loaded(val stored: Stored) : Internal
        data class TrackingLoaded(val tracking: NutritionTracking) : Internal
        data object LoadFailed : Internal
    }
}
