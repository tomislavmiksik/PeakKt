package dev.tomislavmiksik.peak.ui.progress

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.MeasurementSaveResult
import dev.tomislavmiksik.peak.core.domain.model.MeasurementUndo
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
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
    private val clock: Clock,
) : BaseViewModel<ProgressState, ProgressEvent, ProgressAction>(
    initialState = ProgressState(today = LocalDate.now(clock)),
) {
    private var loadJob: Job? = null
    private var syncJob: Job? = null

    init {
        load()
    }

    override fun handleAction(action: ProgressAction) {
        when (action) {
            ProgressAction.Resumed -> sync(userInitiated = false)
            ProgressAction.Refresh -> sync(userInitiated = true)
            ProgressAction.Retry -> load()
            is ProgressAction.OpenSheet -> openSheet(action.focus)
            is ProgressAction.SheetText -> editDraft { copy(texts = texts + (action.field to action.text)) }
            is ProgressAction.WeightAdjust -> editDraft {
                copy(texts = texts + (MeasurementField.Weight to MeasurementForm.adjustWeight(this, action.direction)))
            }

            ProgressAction.SheetCancel -> update { copy(draft = null) }
            ProgressAction.SheetSave -> save()
            is ProgressAction.Undo -> undo(action.undo)
            is ProgressAction.Internal -> onInternal(action)
        }
    }

    private fun onInternal(action: ProgressAction.Internal) {
        when (action) {
            is ProgressAction.Internal.Loaded -> {
                val today = LocalDate.now(clock)
                update {
                    copy(
                        isLoading = false,
                        isError = false,
                        today = today,
                        units = action.units,
                        data = buildProgress(action.measurements, today, action.user.goalWeightKg),
                    )
                }
            }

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

    /** Room, the goal weight and units; a failed read shows the error with Retry, never "no data". */
    private fun load() {
        loadJob?.cancel()
        update { copy(isLoading = data == null, isError = false) }
        loadJob = combine(
            measurementRepository.measurements,
            userRepository.user,
            userRepository.units,
        ) { measurements, user, units -> ProgressAction.Internal.Loaded(measurements, user, units) }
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
                val result = measurementRepository.saveToday(MeasurementForm.values(draft))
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
) {
    val isFirstDay: Boolean get() = !isLoading && !isError && data?.isEmpty != false
}

sealed interface ProgressEvent {
    data class ShowSaved(val result: MeasurementSaveResult) : ProgressEvent
    data object ShowSaveFailed : ProgressEvent
    data object ShowSyncFailed : ProgressEvent
}

sealed interface ProgressAction {
    data object Resumed : ProgressAction
    data object Refresh : ProgressAction
    data object Retry : ProgressAction
    data class OpenSheet(val focus: MeasurementField) : ProgressAction
    data class SheetText(val field: MeasurementField, val text: String) : ProgressAction
    data class WeightAdjust(val direction: Int) : ProgressAction
    data object SheetCancel : ProgressAction
    data object SheetSave : ProgressAction
    data class Undo(val undo: MeasurementUndo) : ProgressAction

    sealed interface Internal : ProgressAction {
        data class Loaded(val measurements: List<Measurement>, val user: User, val units: Units) : Internal
        data object LoadFailed : Internal
        data class Connected(val connected: Boolean) : Internal
        data object SyncDone : Internal
        data class SyncFailed(val userInitiated: Boolean) : Internal
        data class Saved(val result: MeasurementSaveResult) : Internal
        data object SaveFailed : Internal
    }
}
