package dev.tomislavmiksik.peak.ui.progress.history

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.BODY_LENGTH_TYPES
import dev.tomislavmiksik.peak.core.domain.model.MeasurementUndo
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.base.savePeriod
import dev.tomislavmiksik.peak.ui.base.savedPeriod
import dev.tomislavmiksik.peak.ui.progress.MeasurementDraft
import dev.tomislavmiksik.peak.ui.progress.MeasurementField
import dev.tomislavmiksik.peak.ui.progress.MeasurementForm
import dev.tomislavmiksik.peak.ui.progress.ProgressFormat
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Measurement history (TOM-113): one body part's entries, which can be changed and deleted. */
@HiltViewModel
class MeasurementHistoryViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val measurements: MeasurementRepository,
    private val users: UserRepository,
    private val clock: Clock,
) : BaseViewModel<MeasurementHistoryState, MeasurementHistoryEvent, MeasurementHistoryAction>(
    initialState = LocalDate.now(clock).let {
        MeasurementHistoryState(
            today = it,
            chosenType = savedStateHandle.get<String>(TYPE)?.let(MeasurementType::valueOf),
            selection = savedStateHandle.savedPeriod(Period.All, it),
        )
    },
) {
    private var loadJob: Job? = null

    init {
        load()
    }

    override fun handleAction(action: MeasurementHistoryAction) {
        when (action) {
            MeasurementHistoryAction.Retry -> load()
            is MeasurementHistoryAction.SelectType -> {
                savedStateHandle[TYPE] = action.type.name
                update { copy(chosenType = action.type) }
            }
            is MeasurementHistoryAction.SelectPeriod -> {
                savedStateHandle.savePeriod(action.selection, state.today)
                update { copy(selection = action.selection) }
            }
            is MeasurementHistoryAction.Edit -> edit(action.date)
            is MeasurementHistoryAction.EditText -> updateEntry {
                copy(draft = draft.copy(texts = mapOf(field to action.text)))
            }
            MeasurementHistoryAction.EditCancel ->
                if (state.entry?.draft?.isSaving != true) update { copy(entry = null) }
            MeasurementHistoryAction.EditSave -> save()
            MeasurementHistoryAction.EditDelete -> delete()
            is MeasurementHistoryAction.Undo -> undo(action.undo)
            is MeasurementHistoryAction.Internal.Loaded -> {
                val today = LocalDate.now(clock)
                update {
                    copy(
                        isLoading = false,
                        isError = false,
                        today = today,
                        selection = selection.followingToday(before = this.today, today),
                        units = action.units,
                        all = BODY_LENGTH_TYPES.associateWith { WeightTrend.dailyValues(action.measurements, it) },
                    )
                }
            }
            MeasurementHistoryAction.Internal.LoadFailed -> update { copy(isLoading = false, isError = true) }
        }
    }

    private fun load() {
        loadJob?.cancel()
        update { copy(isLoading = true, isError = false) }
        loadJob = combine(
            measurements.measurements,
            users.units,
            MeasurementHistoryAction.Internal::Loaded,
        )
            .onEach { trySendAction(it) }
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                Log.w(TAG, "Loading the measurement history failed", e)
                trySendAction(MeasurementHistoryAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
    }

    private fun edit(date: LocalDate) {
        val cm = state.entries[date] ?: return
        val field = MeasurementField.entries.first { it.type == state.type }
        val text = MeasurementForm.format(ProgressFormat.lengthIn(cm, state.units.length))
        update {
            copy(entry = EditedEntry(date, field, MeasurementDraft(units, mapOf(field to text), focus = field)))
        }
    }

    private fun save() {
        val entry = state.entry?.takeIf { it.draft.canSave } ?: return
        write(entry, MeasurementHistoryEvent::ShowSaved) {
            measurements.saveOn(entry.date, MeasurementForm.values(entry.draft)).undo
        }
    }

    private fun delete() {
        val entry = state.entry?.takeIf { !it.draft.isSaving } ?: return
        write(entry, MeasurementHistoryEvent::ShowDeleted) {
            measurements.deleteLength(entry.date, entry.field.type)
        }
    }

    /** Runs [block] with the dialog busy; a failure keeps it open with what was typed. */
    private fun write(
        entry: EditedEntry,
        done: (MeasurementUndo) -> MeasurementHistoryEvent,
        block: suspend () -> MeasurementUndo,
    ) {
        update { copy(entry = entry.copy(draft = entry.draft.copy(isSaving = true))) }
        viewModelScope.launch {
            try {
                val undo = block()
                update { copy(entry = null) }
                sendEvent(done(undo))
            } catch (e: SQLiteException) {
                Log.w(TAG, "Changing a measurement failed", e)
                updateEntry { copy(draft = draft.copy(isSaving = false)) }
                sendEvent(MeasurementHistoryEvent.ShowFailed)
            }
        }
    }

    private fun undo(undo: MeasurementUndo) {
        viewModelScope.launch {
            try {
                measurements.undo(undo)
            } catch (e: SQLiteException) {
                Log.w(TAG, "Undo failed", e)
                sendEvent(MeasurementHistoryEvent.ShowFailed)
            }
        }
    }

    private inline fun updateEntry(transform: EditedEntry.() -> EditedEntry) {
        val entry = state.entry ?: return
        update { copy(entry = entry.transform()) }
    }

    private inline fun update(transform: MeasurementHistoryState.() -> MeasurementHistoryState) {
        mutableStateFlow.value = state.transform()
    }

    private companion object {
        const val TAG = "MeasurementHistory"
        const val TYPE = "measurement-history-type"
    }
}

/** The entry being changed: its day, and the typed value as New measurement's form holds it. */
data class EditedEntry(val date: LocalDate, val field: MeasurementField, val draft: MeasurementDraft)

data class MeasurementHistoryState(
    val today: LocalDate,
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val units: Units = Units(),
    /** The body part the person tapped; null opens on the first with entries. */
    val chosenType: MeasurementType? = null,
    val selection: PeriodSelection = PeriodSelection(Period.All, today),
    /** Each body part's entries in cm, oldest first. */
    val all: Map<MeasurementType, Map<LocalDate, Double>> = emptyMap(),
    val entry: EditedEntry? = null,
) {
    val type: MeasurementType
        get() = chosenType ?: BODY_LENGTH_TYPES.firstOrNull { !all[it].isNullOrEmpty() } ?: BODY_LENGTH_TYPES.first()

    private val ofType: Map<LocalDate, Double> get() = all[type].orEmpty()

    /** The days with an entry for [type]. */
    val loggedDays: Set<LocalDate> get() = ofType.keys

    /** The entries in the period, oldest first. */
    val entries: Map<LocalDate, Double>
        get() = selection.range(firstDate).let { range -> ofType.filterKeys { it in range } }

    /**
     * The days to list, newest first, each with its entry in cm. A day with only photos ([photoDays]) has none, and
     * counts nowhere else (TOM-174).
     */
    fun rows(photoDays: Set<LocalDate>): List<Pair<LocalDate, Double?>> {
        val range = selection.range(firstListedDay(photoDays))
        return (ofType.keys + photoDays).filter { it in range }.sortedDescending().map { it to ofType[it] }
    }

    /** Where [Period.All] starts, so that the date bar covers every day in [rows] (TOM-179). */
    fun firstListedDay(photoDays: Set<LocalDate>): LocalDate? = (ofType.keys + photoDays).minOrNull()

    val hasAny: Boolean get() = ofType.isNotEmpty()

    /** The very first entry, marked in the list. */
    val firstDate: LocalDate? get() = ofType.keys.firstOrNull()

    /** As of the period's last day. */
    val latestCm: Double? get() = ofType.filterKeys { it <= selection.day }.values.lastOrNull()

    /** Latest minus the first in the period; null without two. */
    val changeCm: Double?
        get() = entries.values.takeIf { it.size > 1 }?.let { it.last() - it.first() }
}

sealed interface MeasurementHistoryEvent {
    data class ShowSaved(val undo: MeasurementUndo) : MeasurementHistoryEvent
    data class ShowDeleted(val undo: MeasurementUndo) : MeasurementHistoryEvent
    data object ShowFailed : MeasurementHistoryEvent
}

sealed interface MeasurementHistoryAction {
    data object Retry : MeasurementHistoryAction
    data class SelectType(val type: MeasurementType) : MeasurementHistoryAction
    data class SelectPeriod(val selection: PeriodSelection) : MeasurementHistoryAction
    data class Edit(val date: LocalDate) : MeasurementHistoryAction
    data class EditText(val text: String) : MeasurementHistoryAction
    data object EditCancel : MeasurementHistoryAction
    data object EditSave : MeasurementHistoryAction
    data object EditDelete : MeasurementHistoryAction
    data class Undo(val undo: MeasurementUndo) : MeasurementHistoryAction

    sealed interface Internal : MeasurementHistoryAction {
        data class Loaded(val measurements: List<Measurement>, val units: Units) : Internal
        data object LoadFailed : Internal
    }
}
