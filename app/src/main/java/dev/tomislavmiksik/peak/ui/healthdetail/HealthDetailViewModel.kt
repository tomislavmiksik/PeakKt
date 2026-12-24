package dev.tomislavmiksik.peak.ui.healthdetail

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.DetailAccess
import dev.tomislavmiksik.peak.core.domain.model.DetailPeriod
import dev.tomislavmiksik.peak.core.domain.model.DetailReport
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.repository.HealthDetailRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** A detail screen behind one of Home's Health Connect numbers (TOM-155). */
@HiltViewModel
class HealthDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val health: HealthDetailRepository,
    users: UserRepository,
    private val clock: Clock,
) : BaseViewModel<HealthDetailState, HealthDetailEvent, HealthDetailAction>(
    initialState = LocalDate.now(clock).let { today ->
        HealthDetailState(
            metric = HealthMetric.valueOf(checkNotNull(savedStateHandle.get<String>(METRIC))),
            period = savedStateHandle.get<String>(PERIOD)?.let(DetailPeriod::valueOf) ?: DetailPeriod.Day,
            day = savedStateHandle.get<String>(DAY)?.let(LocalDate::parse) ?: today,
            today = today,
            isOpening = savedStateHandle.get<String>(DAY) == null && savedStateHandle.get<String>(PERIOD) == null,
        )
    },
) {
    /** The load in flight. A new one cancels it, and [generation] drops what an older one already sent. */
    private var loadJob: Job? = null
    private var generation = 0

    init {
        users.user
            .onEach { trySendAction(HealthDetailAction.Internal.GoalLoaded(it.goalSteps.toLong())) }
            .launchIn(viewModelScope)
        users.units
            .onEach { trySendAction(HealthDetailAction.Internal.UnitsLoaded(it)) }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: HealthDetailAction) {
        when (action) {
            HealthDetailAction.Resume -> resume()
            HealthDetailAction.Retry -> show(state.period, state.day)
            is HealthDetailAction.SelectPeriod -> show(action.period, state.day)
            HealthDetailAction.Earlier -> show(state.period, state.period.shift(state.day, -1))
            HealthDetailAction.Later -> show(state.period, minOf(state.period.shift(state.day, 1), state.today))
            HealthDetailAction.Allow -> sendEvent(
                // Android asks only twice; after a refusal the person allows it in Health Connect.
                if (state.hasAsked) {
                    HealthDetailEvent.OpenHealthConnectSettings
                } else {
                    HealthDetailEvent.RequestPermissions(health.permissions(state.metric))
                },
            )
            HealthDetailAction.PermissionsAnswered -> {
                update { copy(hasAsked = true) }
                load()
            }
            is HealthDetailAction.Internal.GoalLoaded -> update { copy(stepGoal = action.goal) }
            is HealthDetailAction.Internal.UnitsLoaded -> update { copy(units = action.units) }
            is HealthDetailAction.Internal.Loaded ->
                if (action.generation == generation) {
                    update { copy(day = action.day, content = action.content) }
                }
        }
    }

    /** Reads again without a skeleton. After midnight, a screen left on today moves on to the new day. */
    private fun resume() {
        val today = LocalDate.now(clock)
        val wasToday = state.day == state.today
        update { copy(today = today) }
        if (wasToday && state.day != today && !state.isOpening) show(state.period, today) else load()
    }

    /** The old numbers go at once, so they never stand under the new period's name. */
    private fun show(period: DetailPeriod, day: LocalDate) {
        savedStateHandle[PERIOD] = period.name
        savedStateHandle[DAY] = day.toString().takeIf { day != state.today }
        update { copy(period = period, day = day, content = DetailContent.Loading, isOpening = false) }
        load()
    }

    private fun load() {
        loadJob?.cancel()
        val current = ++generation
        val requested = state
        loadJob = viewModelScope.launch {
            var shown = requested
            val content = try {
                val access = health.access(shown.metric)
                if (shown.isOpening && access is DetailAccess.Granted) {
                    shown = shown.copy(day = health.dayOnHome(shown.metric))
                }
                read(shown, access)
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                // Health Connect throws SecurityException, RemoteException, IOException and others.
                Log.w(TAG, "Reading ${shown.metric} failed", e)
                DetailContent.Failed
            }
            sendAction(HealthDetailAction.Internal.Loaded(current, shown.day, content))
        }
    }

    private suspend fun read(shown: HealthDetailState, access: DetailAccess): DetailContent =
        when (access) {
            DetailAccess.NotInstalled -> DetailContent.NotInstalled
            DetailAccess.NoPermission -> DetailContent.NoAccess
            is DetailAccess.Granted -> DetailContent.Loaded(
                report = report(shown),
                mayMissHistory = !access.history &&
                    shown.range.start < shown.today.minusDays(DAYS_WITHOUT_HISTORY),
            )
        }

    private suspend fun report(shown: HealthDetailState): DetailReport {
        val isDay = shown.period == DetailPeriod.Day
        return when (shown.metric) {
            HealthMetric.Steps -> if (isDay) health.stepsOn(shown.day) else health.stepsIn(shown.range)
            HealthMetric.Sleep -> if (isDay) health.sleepOn(shown.day) else health.sleepIn(shown.range)
            HealthMetric.HeartRate -> if (isDay) health.heartRateOn(shown.day) else health.heartRateIn(shown.range)
            HealthMetric.Energy -> if (isDay) health.energyOn(shown.day) else health.energyIn(shown.range)
        }
    }

    private inline fun update(transform: HealthDetailState.() -> HealthDetailState) {
        mutableStateFlow.value = state.transform()
    }

    companion object {
        /** The route's arguments (see `HealthDetailRoute`). */
        const val METRIC = "metric"
        const val DAY = "day"
        private const val PERIOD = "detail-period"
        private const val TAG = "HealthDetail"

        /** How far back Health Connect goes for an app without past data, from when it was first allowed. */
        const val DAYS_WITHOUT_HISTORY = 30L
    }
}

data class HealthDetailState(
    val metric: HealthMetric,
    val period: DetailPeriod,
    /** The day shown, or a day in the week or month shown. */
    val day: LocalDate,
    val today: LocalDate,
    val stepGoal: Long = User().goalSteps.toLong(),
    val units: Units = Units(),
    val content: DetailContent = DetailContent.Loading,
    /** The person has answered Health Connect's permission screen from here. */
    val hasAsked: Boolean = false,
    /** Nothing chosen yet, so the day is that of the number on Home, which can be yesterday's sleep. */
    val isOpening: Boolean = false,
) {
    val range: DayRange get() = period.range(day)
    val canGoLater: Boolean get() = range.end < today
}

sealed interface DetailContent {
    data object Loading : DetailContent
    data object NotInstalled : DetailContent
    data object NoAccess : DetailContent
    data object Failed : DetailContent

    /** [mayMissHistory]: some of these days may hold data that Health Connect hides from Peak. */
    data class Loaded(val report: DetailReport, val mayMissHistory: Boolean = false) : DetailContent
}

sealed interface HealthDetailEvent {
    data class RequestPermissions(val permissions: Set<String>) : HealthDetailEvent
    data object OpenHealthConnectSettings : HealthDetailEvent
}

sealed interface HealthDetailAction {
    data object Resume : HealthDetailAction
    data object Retry : HealthDetailAction
    data class SelectPeriod(val period: DetailPeriod) : HealthDetailAction
    data object Earlier : HealthDetailAction
    data object Later : HealthDetailAction
    data object Allow : HealthDetailAction
    data object PermissionsAnswered : HealthDetailAction

    sealed interface Internal : HealthDetailAction {
        data class GoalLoaded(val goal: Long) : Internal
        data class UnitsLoaded(val units: Units) : Internal
        data class Loaded(val generation: Int, val day: LocalDate, val content: DetailContent) : Internal
    }
}
