package dev.tomislavmiksik.peak.ui.progress

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.domain.WeightAdvice
import dev.tomislavmiksik.peak.core.domain.WeightAdvisor
import dev.tomislavmiksik.peak.core.domain.WeightPlan
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.MeasurementSaveResult
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.ProgressPhotoRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.base.savePeriod
import dev.tomislavmiksik.peak.ui.base.savedPeriod
import dev.tomislavmiksik.peak.ui.progress.photos.PhotoProblem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Progress: weigh-ins, body fat and body measurements, and the New measurement sheet (TOM-104, TOM-113). */
@HiltViewModel
@Suppress("LongParameterList") // Its repositories, the saved sheet and what an import asks for.
class ProgressViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val measurementRepository: MeasurementRepository,
    private val healthConnectRepository: HealthConnectRepository,
    private val userRepository: UserRepository,
    private val photos: ProgressPhotoRepository,
    private val regimenRepository: RegimenRepository,
    private val preferences: PeakPreferencesDataSource,
    private val clock: Clock,
    private val rangeRequests: ProgressRangeRequests = ProgressRangeRequests(),
) : BaseViewModel<ProgressState, ProgressEvent, ProgressAction>(
    initialState = LocalDate.now(clock).let {
        ProgressState(
            today = it,
            draft = savedStateHandle.get<String>(DRAFT)?.let(MeasurementDraft::restored),
            selection = savedStateHandle.savedPeriod(Period.LastQuarter, it),
        )
    },
) {
    /** The sheet came back after Android ended Peak: its hints and units wait for the first load. */
    private var isDraftRestored = state.draft != null

    private var loadJob: Job? = null

    /** Every measurement, the goal and the blocks, as last loaded: the data is rebuilt for the chosen day. */
    private var measurements: List<Measurement> = emptyList()
    private var plan: WeightPlan? = null
    private var syncJob: Job? = null

    init {
        load()
        // What a sheet left behind when Peak was closed for good.
        clearDrafts()
        // See it on Progress, after a Hevy import (TOM-150).
        rangeRequests.range.onEach { period ->
            if (period != null) {
                rangeRequests.clear()
                sendEvent(ProgressEvent.ShowMeasurements)
                trySendAction(ProgressAction.SelectPeriod(PeriodSelection(period, state.today)))
            }
        }.launchIn(viewModelScope)
        // Blocks or grams in the weight advice; falls back to Blocks on a failed read (TOM-137).
        preferences.trackingFlow
            .onEach { trySendAction(ProgressAction.Internal.TrackingLoaded(it)) }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: ProgressAction) {
        when (action) {
            ProgressAction.Resumed -> {
                // After midnight nothing may have changed in Room, and the date bar still says what is today.
                val now = LocalDate.now(clock)
                if (now != state.today) update { onDay(now).rebuilt() }
                sync(userInitiated = false)
            }
            ProgressAction.Refresh -> sync(userInitiated = true)
            ProgressAction.Retry -> load()
            is ProgressAction.OpenSheet -> openSheet(action.focus)
            ProgressAction.LogWeightToday -> {
                // Back to today, but days picked by hand stay (TOM-177).
                if (state.selection.period != Period.Custom) {
                    update { copy(selection = selection.copy(day = today)).rebuilt() }
                }
                openSheet(MeasurementField.Weight)
            }
            is ProgressAction.SheetText -> editDraft { copy(texts = texts + (action.field to action.text)) }
            is ProgressAction.WeightAdjust -> editDraft {
                copy(texts = texts + (MeasurementField.Weight to MeasurementForm.adjustWeight(this, action.direction)))
            }

            is ProgressAction.SheetPhoto -> {
                editDraft { copy(photos = photos + (action.angle to action.file), photoProblem = null) }
                clearDrafts()
            }
            is ProgressAction.SheetPhotoFailed -> editDraft { copy(photoProblem = action.problem) }
            is ProgressAction.SheetPhotoRemove -> {
                editDraft { copy(photos = photos - action.angle, photoProblem = null) }
                clearDrafts()
            }
            ProgressAction.SheetCancel -> closeSheet()
            ProgressAction.SheetSave -> save()
            is ProgressAction.Undo -> undo(action.saved)
            is ProgressAction.SheetDay -> editDraft { withHintsFrom(action.day.coerceAtMost(state.today)) }
            is ProgressAction.SelectPeriod -> update { copy(selection = action.selection.upTo(today)).rebuilt() }
            is ProgressAction.Internal -> onInternal(action)
        }
    }

    private fun onInternal(action: ProgressAction.Internal) {
        when (action) {
            is ProgressAction.Internal.Loaded -> {
                measurements = action.measurements
                plan = action.plan
                update {
                    onDay(LocalDate.now(clock)).copy(
                        isLoading = false,
                        isError = false,
                        units = action.units,
                        loggedDays = action.measurements.mapTo(HashSet()) { it.date },
                    ).rebuilt()
                }
                if (isDraftRestored) {
                    isDraftRestored = false
                    editDraft { copy(units = action.units).withHintsFrom(date ?: state.today) }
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
                closeSheet()
                sendEvent(ProgressEvent.ShowSaved(action.saved))
            }

            is ProgressAction.Internal.SaveFailed -> {
                editDraft { copy(isSaving = false, photoProblem = action.photoProblem) }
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
        update { copy(draft = MeasurementDraft(units, focus = focus, openedOn = today).withHintsFrom(today)) }
    }

    /** The draft for [day], with the latest values up to it as hints. */
    private fun MeasurementDraft.withHintsFrom(day: LocalDate): MeasurementDraft {
        val data = buildProgress(measurements, DayRange(day, day), goalKg = null)
        return copy(
            date = day,
            lastWeightKg = data.latestWeightKg,
            lastBodyFatPercent = data.bodyFatPercent,
            lastLengthsCm = data.latestLengthsCm,
        )
    }

    private fun closeSheet() {
        update { copy(draft = null) }
        clearDrafts()
    }

    /** Deletes the photos copied for the sheet that it no longer has. */
    private fun clearDrafts() {
        val kept = state.draft?.photos?.values.orEmpty()
        viewModelScope.launch { photos.clearDrafts(except = kept) }
    }

    /** The photos first: when the numbers then fail, the photos are taken back and the sheet still has them all. */
    private fun save() {
        val draft = state.draft ?: return
        if (!draft.canSave) return
        editDraft { copy(isSaving = true, photoProblem = null) }
        val date = draft.date ?: state.today
        val values = MeasurementForm.values(draft)
        viewModelScope.launch {
            var photoIds = emptyList<Long>()
            sendAction(
                try {
                    if (draft.photos.isNotEmpty()) photoIds = photos.saveDrafts(date, draft.photos)
                    val result = if (values.isEmpty()) null else measurementRepository.saveOn(date, values)
                    ProgressAction.Internal.Saved(SavedDay(result, photoIds))
                } catch (e: SQLiteException) {
                    Log.w(TAG, "Saving the measurement failed", e)
                    deletePhotos(photoIds)
                    ProgressAction.Internal.SaveFailed()
                } catch (e: IOException) {
                    // Only the class: a file error's message can hold the picture's path.
                    Log.w(TAG, "Saving the photos failed: ${e.javaClass.simpleName}")
                    ProgressAction.Internal.SaveFailed(PhotoProblem.NotSaved)
                },
            )
        }
    }

    private suspend fun deletePhotos(ids: List<Long>) {
        try {
            ids.forEach { photos.delete(it) }
        } catch (e: SQLiteException) {
            Log.w(TAG, "Taking the photos back failed", e)
        }
    }

    private fun undo(saved: SavedDay) {
        viewModelScope.launch {
            try {
                saved.measurements?.let { measurementRepository.undo(it.undo) }
                saved.photoIds.forEach { photos.delete(it) }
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

    /** Following today stays on today when the day turns; an earlier day and a picked range stay put. */
    private fun ProgressState.onDay(today: LocalDate): ProgressState =
        copy(today = today, selection = selection.followingToday(before = this.today, today))

    /** The data and chart for the period, from what was logged up to its last day. */
    private fun ProgressState.rebuilt(): ProgressState {
        val data = buildProgress(measurements, selection.range(loggedDays.minOrNull()), plan?.goalWeightKg)
        // About the blocks from now on, so an earlier day has none (TOM-102).
        val advice = plan?.takeIf { isToday }?.let { WeightAdvisor.advise(data.weight?.daily.orEmpty(), today, it) }
        return copy(data = data, advice = advice).withChart()
    }

    private inline fun update(transform: ProgressState.() -> ProgressState) {
        val new = state.transform()
        if (new.draft !== state.draft) savedStateHandle[DRAFT] = new.draft?.saved()
        if (new.selection != state.selection) savedStateHandle.savePeriod(new.selection, new.today)
        mutableStateFlow.value = new
    }

    private companion object {
        const val TAG = "ProgressViewModel"
        const val DRAFT = "measurement-draft"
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
    /** The period in the date bar: both cards follow it, as of its last day (TOM-165). */
    val selection: PeriodSelection = PeriodSelection(Period.LastQuarter, today),
    /** The weight chart for [selection], rebuilt with the data, the units or the period. */
    val chart: WeightChartModel? = null,
    /** Days with any entry, for the calendar's filled circles. */
    val loggedDays: Set<LocalDate> = emptySet(),
    /** What the weekly weight says about the blocks; null for no banner (TOM-102). */
    val advice: WeightAdvice? = null,
    /** The advice names blocks, or grams and kcal in Calories and macros. */
    val tracking: NutritionTracking = NutritionTracking.Blocks,
) {
    /** Nothing logged on any day: the first-day state, whichever day is chosen. */
    val isFirstDay: Boolean get() = !isLoading && !isError && loggedDays.isEmpty()

    val isToday: Boolean get() = selection.day == today
}

/** The chart for the state's data, period and units. */
internal fun ProgressState.withChart(): ProgressState = copy(
    chart = data?.weight?.let { WeightChartModel.build(it.daily, selection, units.weight, it.goalKg) },
)

/** What New measurement saved for a day, for its message and Undo: null without numbers. */
data class SavedDay(val measurements: MeasurementSaveResult?, val photoIds: List<Long> = emptyList())

sealed interface ProgressEvent {
    data class ShowSaved(val saved: SavedDay) : ProgressEvent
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
    data class Undo(val saved: SavedDay) : ProgressAction

    /** The day the New measurement sheet saves to. */
    data class SheetDay(val day: LocalDate) : ProgressAction

    /** A photo for the sheet, copied into Peak; it replaces only the one the sheet had for the side. */
    data class SheetPhoto(val angle: PhotoAngle, val file: File) : ProgressAction
    data class SheetPhotoFailed(val problem: PhotoProblem) : ProgressAction
    data class SheetPhotoRemove(val angle: PhotoAngle) : ProgressAction

    /** What the date bar shows from now on: an arrow, a chip, a day or a range. */
    data class SelectPeriod(val selection: PeriodSelection) : ProgressAction

    sealed interface Internal : ProgressAction {
        data class Loaded(val measurements: List<Measurement>, val plan: WeightPlan, val units: Units) :
            Internal

        data class TrackingLoaded(val tracking: NutritionTracking) : Internal
        data object LoadFailed : Internal
        data class Connected(val connected: Boolean) : Internal
        data object SyncDone : Internal
        data class SyncFailed(val userInitiated: Boolean) : Internal
        data class Saved(val saved: SavedDay) : Internal
        data class SaveFailed(val photoProblem: PhotoProblem? = null) : Internal
    }
}
