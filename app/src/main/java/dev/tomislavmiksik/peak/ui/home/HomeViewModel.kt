package dev.tomislavmiksik.peak.ui.home

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.home.model.ClimbUiState
import dev.tomislavmiksik.peak.ui.home.model.HealthConnection
import dev.tomislavmiksik.peak.ui.home.model.NutritionToday
import dev.tomislavmiksik.peak.ui.home.model.TodayTiles
import dev.tomislavmiksik.peak.ui.home.model.WeekSteps
import dev.tomislavmiksik.peak.ui.home.model.WeeklyWeight
import dev.tomislavmiksik.peak.ui.home.model.buildWeekSteps
import dev.tomislavmiksik.peak.ui.home.model.buildWeeklyWeight
import dev.tomislavmiksik.peak.ui.home.model.toNutritionToday
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val healthConnectRepository: HealthConnectRepository,
    private val measurementRepository: MeasurementRepository,
    userRepository: UserRepository,
    nutritionRepository: NutritionRepository,
    preferences: PeakPreferencesDataSource,
    private val clock: Clock,
) : BaseViewModel<HomeState, HomeEvent, HomeAction>(
    initialState = HomeState(today = LocalDate.now(clock)),
) {
    /**
     * The status check or data load in flight. Starting a new one cancels it, and [syncGeneration]
     * makes Home ignore results that a cancelled or older sync already sent.
     */
    private var syncJob: Job? = null
    private var syncGeneration = 0
    private var weightJob: Job? = null

    init {
        userRepository.user
            .onEach { trySendAction(HomeAction.Internal.UserLoaded(it)) }
            .launchIn(viewModelScope)
        userRepository.units
            .onEach { trySendAction(HomeAction.Internal.UnitsLoaded(it)) }
            .launchIn(viewModelScope)
        // Blocks, or grams and kcal (TOM-137); the data source falls back to Blocks on a failed read.
        nutritionRepository.today
            .combine(preferences.trackingFlow) { day, tracking -> day.toNutritionToday(tracking) }
            // A failed read leaves the card as it was; Nutrition today shows the error and Retry.
            .catch { e -> if (e !is SQLiteException && e !is IOException) throw e }
            .onEach { trySendAction(HomeAction.Internal.NutritionLoaded(it)) }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: HomeAction) {
        when (action) {
            HomeAction.CheckConnection -> checkConnection(userInitiated = false)
            HomeAction.Refresh -> refresh()
            HomeAction.ConnectClick -> connect()
            is HomeAction.PermissionsResult -> handlePermissionsResult(action.granted)
            HomeAction.OpenHealthConnectSettingsClick -> sendEvent(HomeEvent.OpenHealthConnectSettings)
            HomeAction.GetHealthConnectClick -> sendEvent(HomeEvent.OpenHealthConnectInstall)
            HomeAction.NotNowClick -> update { copy(connection = HealthConnection.NoAppDismissed) }
            is HomeAction.Navigate -> sendEvent(HomeEvent.NavigateTo(action.destination))
            is HomeAction.Internal.UserLoaded -> update {
                copy(userName = action.user.name, stepGoal = action.user.goalSteps.toLong())
            }

            is HomeAction.Internal.UnitsLoaded -> update { copy(units = action.units) }
            is HomeAction.Internal.WeightLoaded -> update { copy(weight = action.weight) }
            is HomeAction.Internal.NutritionLoaded -> update { copy(nutrition = action.nutrition) }
            is HomeAction.Internal.StatusLoaded -> handleStatus(action)
            is HomeAction.Internal.DataLoaded -> handleDataLoaded(action)
            is HomeAction.Internal.SyncFailed -> handleSyncFailed(action)
        }
    }

    /**
     * Runs when Home becomes visible (including after returning from Health Connect settings)
     * and on pull to refresh: checks the connection, then loads data if Peak can read steps.
     */
    private fun checkConnection(userInitiated: Boolean) {
        if (state.connection == HealthConnection.Connecting) return
        val today = LocalDate.now(clock)
        update {
            // On a new day, yesterday's steps and week must not stand in for today's while the
            // sync runs, or if it fails.
            val current = if (today != this.today) withoutHealthData() else this
            current.copy(
                today = today,
                connection = if (current.connection == HealthConnection.Unavailable) {
                    HealthConnection.Checking
                } else {
                    current.connection
                },
            )
        }
        loadWeight()
        startSync(userInitiated) { generation ->
            val status = healthConnectRepository.getStatus()
            sendAction(HomeAction.Internal.StatusLoaded(generation, status, userInitiated))
        }
    }

    private fun refresh() {
        if (state.connection == HealthConnection.Connecting) return
        update { copy(isRefreshing = true) }
        checkConnection(userInitiated = true)
    }

    private fun handleStatus(action: HomeAction.Internal.StatusLoaded) {
        if (action.generation != syncGeneration) return
        when (action.status) {
            HealthConnectStatus.NotInstalled -> update {
                copy(
                    isRefreshing = false,
                    connection = if (connection == HealthConnection.NoAppDismissed) {
                        connection
                    } else {
                        HealthConnection.NoApp
                    },
                ).withoutHealthData()
            }

            HealthConnectStatus.NoPermission -> update {
                copy(
                    isRefreshing = false,
                    connection = if (connection == HealthConnection.Denied) {
                        connection
                    } else {
                        HealthConnection.NoAccess
                    },
                ).withoutHealthData()
            }

            HealthConnectStatus.Connected -> {
                update { copy(connection = HealthConnection.Connected) }
                loadData(action.userInitiated)
            }
        }
    }

    private fun connect() {
        cancelSync()
        update { copy(connection = HealthConnection.Connecting, isRefreshing = false) }
        sendEvent(HomeEvent.LaunchPermissionRequest(healthConnectRepository.getRequiredPermissions()))
    }

    private fun handlePermissionsResult(granted: Set<String>) {
        if (healthConnectRepository.isConnected(granted)) {
            update { copy(connection = HealthConnection.Connected) }
            sendEvent(HomeEvent.ShowMessage(HomeMessage.Connected))
            loadData(userInitiated = false)
            // Pushes weigh-ins saved before connecting and reads Health Connect's (TOM-104).
            loadWeight()
        } else {
            update { copy(connection = HealthConnection.Denied) }
        }
    }

    private fun loadData(userInitiated: Boolean) {
        val today = state.today
        startSync(userInitiated) { generation ->
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val snapshot = async { healthConnectRepository.getTodaySnapshot() }
            val steps = async {
                healthConnectRepository.getStepsForDateRange(monday.minusWeeks(1), today)
            }
            val sessions = async {
                healthConnectRepository.getExerciseSessions(
                    today.minusDays(RECENT_ACTIVITY_DAYS - 1),
                    today,
                )
            }

            val todaySnapshot = snapshot.await()
            sendAction(
                HomeAction.Internal.DataLoaded(
                    generation = generation,
                    userInitiated = userInitiated,
                    steps = todaySnapshot.steps,
                    distanceMeters = todaySnapshot.distanceMeters,
                    tiles = TodayTiles(
                        sleepMinutes = todaySnapshot.sleepDurationMinutes,
                        sleepStart = todaySnapshot.sleepStartTime?.let(LocalTime::parse),
                        sleepEnd = todaySnapshot.sleepEndTime?.let(LocalTime::parse),
                        sleepIsYesterdays = todaySnapshot.sleepDate == today.minusDays(1),
                        heartRate = todaySnapshot.heartRate,
                        totalCalories = todaySnapshot.totalCalories,
                        activeCalories = todaySnapshot.activeCalories,
                        activeMinutes = todaySnapshot.exerciseDurationMinutes,
                        workouts = todaySnapshot.exerciseCount,
                    ),
                    week = buildWeekSteps(steps.await(), today),
                    sessions = sessions.await().take(RECENT_ACTIVITY_LIMIT),
                ),
            )
        }
    }

    /**
     * Weigh-ins live in Room, so the weight card doesn't depend on Health Connect: Room first,
     * then again after Health Connect's weigh-ins are copied in (TOM-104).
     */
    private fun loadWeight() {
        weightJob?.cancel()
        val today = state.today
        weightJob = viewModelScope.launch {
            showWeight(today)
            try {
                measurementRepository.sync()
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                // Health Connect failed: the card keeps Peak's weigh-ins; the next resume tries again.
                Log.w(TAG, "Syncing weigh-ins failed", e)
                return@launch
            }
            showWeight(today)
        }
    }

    private suspend fun showWeight(today: LocalDate) {
        try {
            val weights = measurementRepository.getMeasurementData(MeasurementType.WEIGHT)
            sendAction(HomeAction.Internal.WeightLoaded(buildWeeklyWeight(weights, today)))
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            // Keep the last average on screen; the next resume or refresh tries again.
            Log.w(TAG, "Loading weigh-ins failed", e)
        }
    }

    /**
     * Cancels the sync in flight and starts [block] as the new one. The reads run in their own
     * [coroutineScope], so a failing read lands in the catch below instead of escaping the job.
     */
    private fun startSync(userInitiated: Boolean, block: suspend CoroutineScope.(generation: Int) -> Unit) {
        cancelSync()
        val generation = syncGeneration
        syncJob = viewModelScope.launch {
            try {
                coroutineScope { block(generation) }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Log.w(TAG, "Home sync failed", e)
                sendAction(HomeAction.Internal.SyncFailed(generation, userInitiated))
            }
        }
    }

    private fun cancelSync() {
        syncJob?.cancel()
        syncGeneration++
    }

    private fun handleDataLoaded(action: HomeAction.Internal.DataLoaded) {
        if (action.generation != syncGeneration) return
        update {
            copy(
                isRefreshing = false,
                lastSyncedAt = clock.instant(),
                steps = action.steps,
                distanceMeters = action.distanceMeters,
                tiles = action.tiles,
                week = action.week,
                recentSessions = action.sessions,
            )
        }
        if (action.userInitiated) sendEvent(HomeEvent.ShowMessage(HomeMessage.Refreshed))
    }

    private fun handleSyncFailed(action: HomeAction.Internal.SyncFailed) {
        if (action.generation != syncGeneration) return
        // Old data stays on screen. Without any, the climb card offers Try again instead of
        // a skeleton that would spin forever.
        update {
            copy(
                isRefreshing = false,
                connection = if (lastSyncedAt == null) HealthConnection.Unavailable else connection,
            )
        }
        if (action.userInitiated || state.lastSyncedAt == null) {
            sendEvent(HomeEvent.ShowMessage(HomeMessage.SyncFailed(state.lastSyncedAt)))
        }
    }

    private inline fun update(block: HomeState.() -> HomeState) {
        mutableStateFlow.value = state.block()
    }

    private companion object {
        const val TAG = "HomeViewModel"
        const val RECENT_ACTIVITY_DAYS = 7L
        const val RECENT_ACTIVITY_LIMIT = 3
    }
}

data class HomeState(
    val today: LocalDate,
    val userName: String? = null,
    val stepGoal: Long = User().goalSteps.toLong(),
    val connection: HealthConnection = HealthConnection.Checking,
    val isRefreshing: Boolean = false,
    val lastSyncedAt: Instant? = null,
    val steps: Long = 0,
    val distanceMeters: Double = 0.0,
    /** Null until the first sync finishes. */
    val tiles: TodayTiles? = null,
    val week: WeekSteps? = null,
    val weight: WeeklyWeight? = null,
    /** Weight in kg or lb, distance in km or mi; data stays in metric. */
    val units: Units = Units(),
    val recentSessions: List<ExerciseSession> = emptyList(),
    /** Today's blocks; null until read, or when no day type is saved yet. */
    val nutrition: NutritionToday? = null,
) {
    val climb: ClimbUiState
        get() = when (connection) {
            HealthConnection.Checking -> ClimbUiState.Syncing
            HealthConnection.Unavailable -> ClimbUiState.Unavailable
            HealthConnection.NoApp -> ClimbUiState.NoApp
            HealthConnection.NoAppDismissed -> ClimbUiState.Hidden
            HealthConnection.NoAccess -> ClimbUiState.NoAccess
            HealthConnection.Connecting -> ClimbUiState.Connecting
            HealthConnection.Denied -> ClimbUiState.Denied
            HealthConnection.Connected -> if (lastSyncedAt == null) {
                ClimbUiState.Syncing
            } else {
                ClimbUiState.Progress(steps, stepGoal, distanceMeters, lastSyncedAt, units.distance)
            }
        }

    val isConnected: Boolean get() = connection == HealthConnection.Connected

    /**
     * Clears everything that came from Health Connect, so the next sync starts from Syncing (and
     * can end in Unavailable). Weigh-ins come from Room and stay.
     */
    fun withoutHealthData(): HomeState = copy(
        lastSyncedAt = null,
        steps = 0,
        distanceMeters = 0.0,
        tiles = null,
        week = null,
        recentSessions = emptyList(),
    )
}

/** Screens Home links to. */
enum class HomeDestination { Profile, Steps, Sleep, HeartRate, Energy, Weight, Nutrition, AddFood, Activity }

sealed interface HomeMessage {
    data object Connected : HomeMessage
    data object Refreshed : HomeMessage
    data class SyncFailed(val lastSyncedAt: Instant?) : HomeMessage
}

sealed class HomeEvent {
    data class NavigateTo(val destination: HomeDestination) : HomeEvent()
    data class LaunchPermissionRequest(val permissions: Set<String>) : HomeEvent()
    data object OpenHealthConnectSettings : HomeEvent()
    data object OpenHealthConnectInstall : HomeEvent()
    data class ShowMessage(val message: HomeMessage) : HomeEvent()
}

sealed class HomeAction {
    data object CheckConnection : HomeAction()
    data object Refresh : HomeAction()
    data object ConnectClick : HomeAction()
    data class PermissionsResult(val granted: Set<String>) : HomeAction()
    data object OpenHealthConnectSettingsClick : HomeAction()
    data object GetHealthConnectClick : HomeAction()
    data object NotNowClick : HomeAction()
    data class Navigate(val destination: HomeDestination) : HomeAction()

    sealed class Internal : HomeAction() {
        data class UserLoaded(val user: User) : Internal()
        data class UnitsLoaded(val units: Units) : Internal()
        data class WeightLoaded(val weight: WeeklyWeight?) : Internal()
        data class NutritionLoaded(val nutrition: NutritionToday?) : Internal()

        /** [generation] identifies the sync that produced a result; stale ones are ignored. */
        data class StatusLoaded(
            val generation: Int,
            val status: HealthConnectStatus,
            val userInitiated: Boolean,
        ) : Internal()

        data class DataLoaded(
            val generation: Int,
            val userInitiated: Boolean,
            val steps: Long,
            val distanceMeters: Double,
            val tiles: TodayTiles,
            val week: WeekSteps,
            val sessions: List<ExerciseSession>,
        ) : Internal()

        data class SyncFailed(val generation: Int, val userInitiated: Boolean) : Internal()
    }
}
