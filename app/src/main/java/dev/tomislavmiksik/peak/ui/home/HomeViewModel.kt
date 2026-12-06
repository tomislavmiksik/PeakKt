package dev.tomislavmiksik.peak.ui.home

import android.util.Log
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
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
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val healthConnectRepository: HealthConnectRepository,
    private val measurementRepository: MeasurementRepository,
    userRepository: UserRepository,
) : BaseViewModel<HomeState, HomeEvent, HomeAction>(
    initialState = HomeState(today = LocalDate.now()),
) {
    init {
        userRepository.user
            .onEach { trySendAction(HomeAction.Internal.UserLoaded(it)) }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: HomeAction) {
        when (action) {
            HomeAction.CheckConnection -> checkConnection()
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

            is HomeAction.Internal.StatusLoaded -> handleStatus(action.status)
            is HomeAction.Internal.DataLoaded -> handleDataLoaded(action)
            is HomeAction.Internal.LoadFailed -> handleLoadFailed(action.userInitiated)
        }
    }

    /** Runs when Home becomes visible, including after returning from Health Connect settings. */
    private fun checkConnection() {
        if (state.connection == HealthConnection.Connecting) return
        update { copy(today = LocalDate.now()) }
        viewModelScope.launch {
            val status = try {
                healthConnectRepository.getStatus()
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Log.w(TAG, "Health Connect status check failed", e)
                // Keep whatever we showed last; the user can pull to refresh.
                return@launch
            }
            sendAction(HomeAction.Internal.StatusLoaded(status))
        }
    }

    private fun handleStatus(status: HealthConnectStatus) {
        when (status) {
            HealthConnectStatus.NotInstalled -> update {
                copy(
                    connection = if (connection == HealthConnection.NoAppDismissed) {
                        connection
                    } else {
                        HealthConnection.NoApp
                    },
                )
            }

            HealthConnectStatus.NoPermission -> update {
                copy(
                    connection = if (connection == HealthConnection.Denied) {
                        connection
                    } else {
                        HealthConnection.NoAccess
                    },
                    tiles = null,
                    week = null,
                    recentSessions = emptyList(),
                )
            }

            HealthConnectStatus.Connected -> {
                update { copy(connection = HealthConnection.Connected) }
                load(userInitiated = false)
            }
        }
    }

    private fun connect() {
        update { copy(connection = HealthConnection.Connecting) }
        sendEvent(HomeEvent.LaunchPermissionRequest(healthConnectRepository.getRequiredPermissions()))
    }

    private fun handlePermissionsResult(granted: Set<String>) {
        if (healthConnectRepository.isConnected(granted)) {
            update { copy(connection = HealthConnection.Connected) }
            sendEvent(HomeEvent.ShowMessage(HomeMessage.Connected))
            load(userInitiated = false)
        } else {
            update { copy(connection = HealthConnection.Denied) }
        }
    }

    private fun refresh() {
        update { copy(isRefreshing = true, today = LocalDate.now()) }
        if (state.connection == HealthConnection.Connected) {
            load(userInitiated = true)
        } else {
            // Nothing to sync yet; just recheck whether access was granted meanwhile.
            update { copy(isRefreshing = false) }
            checkConnection()
        }
    }

    private fun load(userInitiated: Boolean) {
        val today = state.today
        viewModelScope.launch {
            try {
                // Throws when Health Connect can't be reached; the reads below fall back to
                // empty data instead, so this is what tells a failed sync from a quiet day.
                if (userInitiated) healthConnectRepository.getStatus()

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
                val weights = async {
                    measurementRepository.getMeasurementData(MeasurementType.WEIGHT)
                }

                val todaySnapshot = snapshot.await()
                sendAction(
                    HomeAction.Internal.DataLoaded(
                        userInitiated = userInitiated,
                        steps = todaySnapshot.steps,
                        distanceMeters = todaySnapshot.distanceMeters,
                        tiles = TodayTiles(
                            sleepMinutes = todaySnapshot.sleepDurationMinutes,
                            sleepStart = todaySnapshot.sleepStartTime,
                            sleepEnd = todaySnapshot.sleepEndTime,
                            heartRate = todaySnapshot.heartRate,
                            totalCalories = todaySnapshot.totalCalories,
                            activeCalories = todaySnapshot.activeCalories,
                            activeMinutes = todaySnapshot.exerciseDurationMinutes,
                            workouts = todaySnapshot.exerciseCount,
                        ),
                        week = buildWeekSteps(steps.await(), today),
                        weight = buildWeeklyWeight(weights.await(), today),
                        sessions = sessions.await().take(RECENT_ACTIVITY_LIMIT),
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                Log.w(TAG, "Home sync failed", e)
                sendAction(HomeAction.Internal.LoadFailed(userInitiated))
            }
        }
    }

    private fun handleDataLoaded(action: HomeAction.Internal.DataLoaded) {
        update {
            copy(
                isRefreshing = false,
                lastSyncedAt = Instant.now(),
                steps = action.steps,
                distanceMeters = action.distanceMeters,
                tiles = action.tiles,
                week = action.week,
                weight = action.weight,
                recentSessions = action.sessions,
            )
        }
        if (action.userInitiated) sendEvent(HomeEvent.ShowMessage(HomeMessage.Refreshed))
    }

    private fun handleLoadFailed(userInitiated: Boolean) {
        update { copy(isRefreshing = false) }
        // Old data stays on screen; only say something when the user asked for the sync.
        if (userInitiated || state.lastSyncedAt == null) {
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
    val recentSessions: List<ExerciseSession> = emptyList(),
    /** Stays null until the nutrition data layer lands (TOM-98, TOM-100). */
    val nutrition: NutritionToday? = null,
) {
    val climb: ClimbUiState
        get() = when (connection) {
            HealthConnection.Checking -> ClimbUiState.Syncing
            HealthConnection.NoApp -> ClimbUiState.NoApp
            HealthConnection.NoAppDismissed -> ClimbUiState.Hidden
            HealthConnection.NoAccess -> ClimbUiState.NoAccess
            HealthConnection.Connecting -> ClimbUiState.Connecting
            HealthConnection.Denied -> ClimbUiState.Denied
            HealthConnection.Connected -> if (lastSyncedAt == null) {
                ClimbUiState.Syncing
            } else {
                ClimbUiState.Progress(steps, stepGoal, distanceMeters, lastSyncedAt)
            }
        }

    val isConnected: Boolean get() = connection == HealthConnection.Connected
}

/** Screens Home links to. Most aren't designed yet and open a placeholder (TOM-119). */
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
        data class StatusLoaded(val status: HealthConnectStatus) : Internal()
        data class DataLoaded(
            val userInitiated: Boolean,
            val steps: Long,
            val distanceMeters: Double,
            val tiles: TodayTiles,
            val week: WeekSteps,
            val weight: WeeklyWeight?,
            val sessions: List<ExerciseSession>,
        ) : Internal()

        data class LoadFailed(val userInitiated: Boolean) : Internal()
    }
}
