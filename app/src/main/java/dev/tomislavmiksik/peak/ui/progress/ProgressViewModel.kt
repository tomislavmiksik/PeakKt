package dev.tomislavmiksik.peak.ui.progress

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.domain.WeightAdvice
import dev.tomislavmiksik.peak.core.domain.WeightAdvisor
import dev.tomislavmiksik.peak.core.domain.WeightPlan
import dev.tomislavmiksik.peak.core.domain.model.MeasurementSaveResult
import dev.tomislavmiksik.peak.core.domain.model.MeasurementUndo
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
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
import kotlin.coroutines.cancellation.CancellationException

/** Progress: weigh-ins, body fat and body measurements, and the New measurement sheet (TOM-104, TOM-113). */
@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val measurementRepository: MeasurementRepository,
    private val healthConnectRepository: HealthConnectRepository,
    private val userRepository: UserRepository,
    private val regimenRepository: RegimenRepository,
    private val preferences: PeakPreferencesDataSource,
    private val clock: Clock,
    private val rangeRequests: ProgressRangeRequests = ProgressRangeRequests(),
) : BaseViewModel<ProgressState, ProgressEvent, ProgressAction>(
    initialState = ProgressState(today = LocalDate.now(clock)),
) {
    private var loadJob: Job? = null

    /** Every measurement, the goal and the blocks, as last loaded: the data is rebuilt for the chosen day. */
    private var measurements: List<Measurement> = emptyList()
    private var plan: WeightPlan? = null
    private var syncJob: Job? = null

    init {
        load()
        // See it on Progress, after a Hevy import (TOM-150).
        rangeRequests.range.onEach { range ->
            if (range != null) {
                rangeRequests.clear()
                sendEvent(ProgressEvent.ShowMeasurements)
                trySendAction(ProgressAction.SelectRange(range))
            }
        }.launchIn(viewModelScope)
        // Blocks or grams in the weight advice; falls back to Blocks on a failed read (TOM-137).
        preferences.trackingFlow
            .onEach { trySendAction(ProgressAction.Internal.TrackingLoaded(it)) }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: ProgressAction) {
        when (action) {
            ProgressAction.Resumed -> sync(userInitiated = false)
            ProgressAction.Refresh -> sync(userInitiated = true)
            ProgressAction.Retry -> load()
            is ProgressAction.OpenSheet -> openSheet(action.focus)
            ProgressAction.LogWeightToday -> {
                update { copy(date = today, customStart = null).rebuilt() }
                openSheet(MeasurementField.Weight)
            }
            is ProgressAction.SheetText -> editDraft { copy(texts = texts + (action.field to action.text)) }
            is ProgressAction.WeightAdjust -> editDraft {
                copy(texts = texts + (MeasurementField.Weight to MeasurementForm.adjustWeight(this, action.direction)))
            }

            ProgressAction.SheetCancel -> update { copy(draft = null) }
            ProgressAction.SheetSave -> save()
            is ProgressAction.Undo -> undo(action.undo)
            is ProgressAction.SelectRange -> update { copy(range = action.range, customStart = null).withChart() }
            is ProgressAction.SelectDate -> update {
                copy(date = action.date.coerceAtMost(today), customStart = null).rebuilt()
            }

            is ProgressAction.SelectCustomRange -> update {
                val end = maxOf(action.start, action.end).coerceAtMost(today)
                val start = minOf(action.start, action.end).coerceAtMost(end)
                copy(date = end, customStart = start).rebuilt()
            }
            is ProgressAction.Internal -> onInternal(action)
        }
    }

    private fun onInternal(action: ProgressAction.Internal) {
        when (action) {
            is ProgressAction.Internal.Loaded -> {
                val today = LocalDate.now(clock)
                measurements = action.measurements
                plan = action.plan
                update {
                    // Following today stays on today when the day turns; an earlier day stays put.
                    val date = if (date >= this.today) today else date.coerceAtMost(today)
                    copy(
                        isLoading = false,
                        isError = false,
                        today = today,
                        date = date,
                        units = action.units,
                        loggedDays = action.measurements.mapTo(HashSet()) { it.date },
                    ).rebuilt()
                }
            }

            is ProgressAction.Internal.TrackingLoaded -> update { copy(tracking = action.tracking) }
            ProgressAction.Internal.LoadFailed -> update { copy(isLoading = false, isError = true) }
            is ProgressAction.Internal.Connected -> update { copy(isConnected = action.connected) }
            ProgressAction.Internal.SyncDone -> update { copy(isRefreshing = false) }
            is ProgressAction.Internal.SyncFailed -> {
                update { copy(isRefreshing = false) }
                if (action.userInitiated) sendEvent(ProgressEvent.ShowSyncFailed)
            }

            is ProgressAction.Internal.Saved -> {
                update { copy(draft = null) }
                sendEvent(ProgressEvent.ShowSaved(action.result))
            }

            ProgressAction.Internal.SaveFailed -> {
                editDraft { copy(isSaving = false) }
                sendEvent(ProgressEvent.ShowSaveFailed)
            }
        }
    }

    /** Room, the goal, the blocks and units; a failed read shows the error with Retry, never "no data". */
    private fun load() {
        loadJob?.cancel()
        update { copy(isLoading = data == null, isError = false) }
        loadJob = combine(
            measurementRepository.measurements,
            userRepository.user,
            userRepository.units,
            combine(
                regimenRepository.blockSizes,
                regimenRepository.dayTargets,
                regimenRepository.targetsChangedOn,
                ::Triple,
            ),
        ) { measurements, user, units, (sizes, targets, changedOn) ->
            ProgressAction.Internal.Loaded(
                measurements = measurements,
                plan = WeightPlan(
                    goal = user.weightGoal,
                    pace = user.weightGoalPace,
                    goalWeightKg = user.goalWeightKg,
                    blockSizes = sizes,
                    dayTargets = targets,
                    targetsChangedOn = changedOn,
                ),
                units = units,
            )
        }
            .onEach { trySendAction(it) }
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                Log.w(TAG, "Loading measurements failed", e)
                trySendAction(ProgressAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
    }

    /**
     * Reads Health Connect into Peak and pushes Peak's entries, on opening and on pull to refresh.
     * The cards follow Room, so a failure leaves them as they were.
     */
    private fun sync(userInitiated: Boolean) {
        if (syncJob?.isActive == true && !userInitiated) return
        syncJob?.cancel()
        if (userInitiated) update { copy(isRefreshing = true) }
        syncJob = viewModelScope.launch {
            try {
                val access = healthConnectRepository.bodyAccess()
                sendAction(ProgressAction.Internal.Connected(access.isConnected))
                measurementRepository.sync()
                sendAction(ProgressAction.Internal.SyncDone)
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                // Health Connect throws SecurityException, RemoteException, IOException and more.
                Log.w(TAG, "Health Connect sync failed", e)
                sendAction(ProgressAction.Internal.SyncFailed(userInitiated))
            }
        }
    }

    private fun openSheet(focus: MeasurementField) {
        val data = state.data
        update {
            copy(
                draft = MeasurementDraft(
                    units = units,
                    lastWeightKg = data?.latestWeightKg,
                    lastBodyFatPercent = data?.bodyFatPercent,
                    lastLengthsCm = data?.latestLengthsCm.orEmpty(),
                    focus = focus,
                    date = date,
                    today = today,
                ),
            )
        }
    }

    private fun save() {
        val draft = state.draft ?: return
        if (!draft.canSave) return
        editDraft { copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val result = measurementRepository.saveOn(state.date, MeasurementForm.values(draft))
                sendAction(ProgressAction.Internal.Saved(result))
            } catch (e: SQLiteException) {
                Log.w(TAG, "Saving the measurement failed", e)
                sendAction(ProgressAction.Internal.SaveFailed)
            }
        }
    }

    private fun undo(undo: MeasurementUndo) {
        viewModelScope.launch {
            try {
                measurementRepository.undo(undo)
            } catch (e: SQLiteException) {
                Log.w(TAG, "Undo failed", e)
                sendEvent(ProgressEvent.ShowSaveFailed)
            }
        }
    }

    private inline fun editDraft(transform: MeasurementDraft.() -> MeasurementDraft) {
        val draft = state.draft ?: return
        update { copy(draft = draft.transform()) }
    }

    /** The data and chart as of [ProgressState.date]: only what was logged up to that day. */
    private fun ProgressState.rebuilt(): ProgressState {
        val data = buildProgress(measurements.filter { it.date <= date }, date, plan?.goalWeightKg)
        // About the blocks from now on, so an earlier day has none (TOM-102).
        val advice = plan?.takeIf { isToday }?.let { WeightAdvisor.advise(data.weight?.daily.orEmpty(), today, it) }
        return copy(data = data, advice = advice).withChart()
    }

    private inline fun update(transform: ProgressState.() -> ProgressState) {
        mutableStateFlow.value = state.transform()
    }

    private companion object {
        const val TAG = "ProgressViewModel"
    }
}

data class ProgressState(
    val today: LocalDate,
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val units: Units = Units(),
    val data: ProgressData? = null,
    /** Peak can read weight from Health Connect: the weight card says where it comes from. */
    val isConnected: Boolean = false,
    val isRefreshing: Boolean = false,
    /** The open New measurement sheet, or null. */
    val draft: MeasurementDraft? = null,
    /** The weight chart's range; 3M until the person picks another (change 0023). */
    val range: ChartRange = ChartRange.QUARTER,
    /** The weight chart for [range], rebuilt with the data, the units or the range. */
    val chart: WeightChartModel? = null,
    /** The day Progress shows (today by default): everything is as of this day (change 0023). */
    val date: LocalDate = today,
    /** A range picked in the calendar starts here and ends on [date]; null for a range chip. */
    val customStart: LocalDate? = null,
    /** Days with any entry, for the calendar's filled circles. */
    val loggedDays: Set<LocalDate> = emptySet(),
    /** What the weekly weight says about the blocks; null for no banner (TOM-102). */
    val advice: WeightAdvice? = null,
    /** The advice names blocks, or grams and kcal in Calories and macros. */
    val tracking: NutritionTracking = NutritionTracking.Blocks,
) {
    /** Nothing logged on any day: the first-day state, whichever day is chosen. */
    val isFirstDay: Boolean get() = !isLoading && !isError && loggedDays.isEmpty()

    val isToday: Boolean get() = date == today
}

/** The chart for the state's data, range and units. */
internal fun ProgressState.withChart(): ProgressState = copy(
    chart = data?.weight?.let { WeightChartModel.build(it.daily, date, range, units.weight, it.goalKg, customStart) },
)

sealed interface ProgressEvent {
    data class ShowSaved(val result: MeasurementSaveResult) : ProgressEvent
    data object ShowSaveFailed : ProgressEvent
    data object ShowSyncFailed : ProgressEvent

    /** Something asked for the weight chart: leave the Photos tab. */
    data object ShowMeasurements : ProgressEvent
}

sealed interface ProgressAction {
    data object Resumed : ProgressAction
    data object Refresh : ProgressAction
    data object Retry : ProgressAction
    data class OpenSheet(val focus: MeasurementField) : ProgressAction

    /** Log weight on Weight history (TOM-113): back to today with New measurement open. */
    data object LogWeightToday : ProgressAction
    data class SheetText(val field: MeasurementField, val text: String) : ProgressAction
    data class WeightAdjust(val direction: Int) : ProgressAction
    data object SheetCancel : ProgressAction
    data object SheetSave : ProgressAction
    data class Undo(val undo: MeasurementUndo) : ProgressAction
    data class SelectRange(val range: ChartRange) : ProgressAction

    /** ◀, ▶ or a day picked in the calendar; clears a picked range. */
    data class SelectDate(val date: LocalDate) : ProgressAction

    /** A range picked in the calendar: the chart spans it and the day becomes [end]. */
    data class SelectCustomRange(val start: LocalDate, val end: LocalDate) : ProgressAction

    sealed interface Internal : ProgressAction {
        data class Loaded(val measurements: List<Measurement>, val plan: WeightPlan, val units: Units) :
            Internal

        data class TrackingLoaded(val tracking: NutritionTracking) : Internal
        data object LoadFailed : Internal
        data class Connected(val connected: Boolean) : Internal
        data object SyncDone : Internal
        data class SyncFailed(val userInitiated: Boolean) : Internal
        data class Saved(val result: MeasurementSaveResult) : Internal
        data object SaveFailed : Internal
    }
}
