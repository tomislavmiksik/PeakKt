package dev.tomislavmiksik.peak.ui.progress.history

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.base.savePeriod
import dev.tomislavmiksik.peak.ui.base.savedPeriod
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Weight history (TOM-113): it opens on today, whichever period Progress shows. */
@HiltViewModel
class WeightHistoryViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val measurements: MeasurementRepository,
    private val users: UserRepository,
    private val clock: Clock,
) : BaseViewModel<WeightHistoryState, Unit, WeightHistoryAction>(
    initialState = LocalDate.now(clock).let {
        WeightHistoryState(today = it, selection = savedStateHandle.savedPeriod(Period.LastQuarter, it))
    },
) {
    private var loadJob: Job? = null
    private var loaded: WeightHistoryAction.Loaded? = null

    init {
        load()
    }

    override fun handleAction(action: WeightHistoryAction) {
        when (action) {
            WeightHistoryAction.Retry -> load()
            is WeightHistoryAction.SelectPeriod -> {
                savedStateHandle.savePeriod(action.selection, state.today)
                update { copy(selection = action.selection).rebuilt() }
            }
            is WeightHistoryAction.Loaded -> {
                loaded = action
                val today = LocalDate.now(clock)
                update {
                    copy(
                        isLoading = false,
                        isError = false,
                        today = today,
                        selection = selection.followingToday(before = this.today, today),
                        loggedDays = action.daily.keys,
                    ).rebuilt()
                }
            }
            WeightHistoryAction.LoadFailed -> update { copy(isLoading = false, isError = true) }
        }
    }

    private fun load() {
        loadJob?.cancel()
        update { copy(isLoading = true, isError = false) }
        loadJob = combine(measurements.measurements, users.user, users.units) { all, user, units ->
            WeightHistoryAction.Loaded(
                daily = WeightTrend.dailyValues(all, MeasurementType.WEIGHT),
                goalKg = user.goalWeightKg,
                unit = units.weight,
            )
        }
            .onEach { trySendAction(it) }
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                Log.w(TAG, "Loading the weight history failed", e)
                trySendAction(WeightHistoryAction.LoadFailed)
            }
            .launchIn(viewModelScope)
    }

    private fun WeightHistoryState.rebuilt(): WeightHistoryState {
        val data = loaded ?: return this
        return copy(
            unit = data.unit,
            history = WeightHistory.build(data.daily, selection, data.unit, data.goalKg),
        )
    }

    private inline fun update(transform: WeightHistoryState.() -> WeightHistoryState) {
        mutableStateFlow.value = state.transform()
    }

    private companion object {
        const val TAG = "WeightHistory"
    }
}

data class WeightHistoryState(
    val today: LocalDate,
    val selection: PeriodSelection = PeriodSelection(Period.LastQuarter, today),
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val unit: WeightUnit = WeightUnit.KG,
    /** Null without any weigh-in up to the period's last day. */
    val history: WeightHistory? = null,
    /** The days with a weigh-in. */
    val loggedDays: Set<LocalDate> = emptySet(),
)

sealed interface WeightHistoryAction {
    data object Retry : WeightHistoryAction
    data class SelectPeriod(val selection: PeriodSelection) : WeightHistoryAction

    /** What the repositories hold, each day's weigh-in in kg. */
    data class Loaded(val daily: Map<LocalDate, Double>, val goalKg: Double?, val unit: WeightUnit) :
        WeightHistoryAction

    data object LoadFailed : WeightHistoryAction
}
