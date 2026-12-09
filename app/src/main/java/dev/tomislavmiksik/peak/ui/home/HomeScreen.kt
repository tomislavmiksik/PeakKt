package dev.tomislavmiksik.peak.ui.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.ExerciseCategory
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.HeaderAction
import dev.tomislavmiksik.peak.ui.base.components.PeakPullRefresh
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.ScreenHeader
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.home.components.ClimbCard
import dev.tomislavmiksik.peak.ui.home.components.NutritionCard
import dev.tomislavmiksik.peak.ui.home.components.RecentActivityCard
import dev.tomislavmiksik.peak.ui.home.components.TodayTilesGrid
import dev.tomislavmiksik.peak.ui.home.components.WeekChartCard
import dev.tomislavmiksik.peak.ui.home.components.WeightCard
import dev.tomislavmiksik.peak.ui.home.components.homeHorizontalPadding
import dev.tomislavmiksik.peak.ui.home.components.relativeAge
import dev.tomislavmiksik.peak.ui.home.model.HealthConnection
import dev.tomislavmiksik.peak.ui.home.model.TodayTiles
import dev.tomislavmiksik.peak.ui.home.model.WeeklyWeight
import dev.tomislavmiksik.peak.ui.home.model.buildWeekSteps
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    onNavigate: (HomeDestination) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted -> viewModel.trySendAction(HomeAction.PermissionsResult(granted)) }

    // Also catches the user coming back from Health Connect settings or Google Play.
    LifecycleResumeEffect(viewModel) {
        viewModel.trySendAction(HomeAction.CheckConnection)
        onPauseOrDispose {}
    }

    val connectedText = stringResource(R.string.home_snackbar_connected)
    val refreshedText = stringResource(R.string.home_snackbar_refreshed)
    val failedText = stringResource(R.string.home_snackbar_failed)
    val retryText = stringResource(R.string.common_retry)
    EventsEffect(viewModel) { event ->
        when (event) {
            is HomeEvent.NavigateTo -> onNavigate(event.destination)
            is HomeEvent.LaunchPermissionRequest -> permissionLauncher.launch(event.permissions)
            HomeEvent.OpenHealthConnectSettings -> context.openHealthConnectSettings()
            HomeEvent.OpenHealthConnectInstall -> context.openHealthConnectInstall()
            is HomeEvent.ShowMessage -> scope.launch {
                val visuals = when (val message = event.message) {
                    HomeMessage.Connected -> ToneSnackbarVisuals(connectedText, SnackbarTone.Success)
                    HomeMessage.Refreshed -> ToneSnackbarVisuals(refreshedText, SnackbarTone.Success)
                    is HomeMessage.SyncFailed -> ToneSnackbarVisuals(
                        message = message.lastSyncedAt?.let { relativeAge(it) }
                            ?.let { context.getString(R.string.home_snackbar_failed_with_age, it) }
                            ?: failedText,
                        tone = SnackbarTone.Error,
                        actionLabel = retryText,
                    )
                }
                snackbarHostState.currentSnackbarData?.dismiss()
                if (snackbarHostState.showSnackbar(visuals) == SnackbarResult.ActionPerformed) {
                    viewModel.trySendAction(HomeAction.Refresh)
                }
            }
        }
    }

    HomeContent(
        state = state,
        onAction = viewModel::trySendAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
private fun HomeContent(
    state: HomeState,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val navigate = { destination: HomeDestination -> onAction(HomeAction.Navigate(destination)) }
    Box(modifier = modifier.fillMaxSize()) {
        PeakPullRefresh(
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(HomeAction.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = PeakSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
            ) {
                item(key = "header") {
                    ScreenHeader(
                        subtitle = state.today.format(
                            DateTimeFormatter.ofPattern(HEADER_DATE_PATTERN, LocalConfiguration.current.locales[0]),
                        ),
                        title = state.userName?.takeIf { it.isNotBlank() }
                            ?.let { stringResource(R.string.home_greeting, it.substringBefore(' ')) }
                            ?: stringResource(R.string.home_greeting_no_name),
                        action = HeaderAction.Avatar(
                            userName = state.userName,
                            onClick = { navigate(HomeDestination.Profile) },
                        ),
                    )
                }
                item(key = "climb") {
                    ClimbCard(
                        state = state.climb,
                        onStepsClick = { navigate(HomeDestination.Steps) },
                        onConnectClick = { onAction(HomeAction.ConnectClick) },
                        onOpenSettingsClick = { onAction(HomeAction.OpenHealthConnectSettingsClick) },
                        onGetHealthConnectClick = { onAction(HomeAction.GetHealthConnectClick) },
                        onNotNowClick = { onAction(HomeAction.NotNowClick) },
                        onRetryClick = { onAction(HomeAction.Refresh) },
                        modifier = homeHorizontalPadding,
                    )
                }
                item(key = "tiles") {
                    TodayTilesGrid(
                        tiles = state.tiles ?: TodayTiles.NoData,
                        onTileClick = navigate,
                        modifier = homeHorizontalPadding,
                    )
                }
                item(key = "nutrition") {
                    NutritionCard(
                        nutrition = state.nutrition,
                        onClick = { navigate(HomeDestination.Nutrition) },
                        onLogFirstMealClick = { navigate(HomeDestination.AddFood) },
                        modifier = homeHorizontalPadding,
                    )
                }
                // Weigh-ins come from Room, so they show during the connect flow too, once
                // there are any; the empty "Log your weight" card waits until it's over.
                if (state.connection !in connectFlow || state.weight != null) {
                    item(key = "weight") {
                        WeightCard(
                            weight = state.weight,
                            onClick = { navigate(HomeDestination.Weight) },
                            modifier = homeHorizontalPadding,
                        )
                    }
                }
                // The rest needs Health Connect data.
                if (state.connection !in connectFlow) {
                    state.week?.let { week ->
                        item(key = "week") {
                            WeekChartCard(
                                week = week,
                                goal = state.stepGoal,
                                onClick = { navigate(HomeDestination.Activity) },
                                modifier = homeHorizontalPadding,
                            )
                        }
                    }
                    item(key = "recent") {
                        RecentActivityCard(
                            sessions = state.recentSessions,
                            onAllClick = { navigate(HomeDestination.Activity) },
                            today = state.today,
                            modifier = homeHorizontalPadding,
                        )
                    }
                }
            }
        }
        PeakSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

private val connectFlow = setOf(
    HealthConnection.Connecting,
    HealthConnection.Denied,
    HealthConnection.NoApp,
)

private fun Context.openHealthConnectSettings() {
    try {
        startActivity(
            Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: ActivityNotFoundException) {
        openHealthConnectInstall()
    }
}

private fun Context.openHealthConnectInstall() {
    val uri = Uri.parse(
        "market://details?id=$HEALTH_CONNECT_PACKAGE&url=healthconnect%3A%2F%2Fonboarding",
    )
    try {
        startActivity(
            Intent(Intent.ACTION_VIEW, uri)
                .setPackage(PLAY_STORE_PACKAGE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: ActivityNotFoundException) {
        startActivity(
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private const val HEADER_DATE_PATTERN = "EEEE, MMMM d"
private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"
private const val PLAY_STORE_PACKAGE = "com.android.vending"

//region Previews
private val previewToday = LocalDate.of(2026, 12, 1)

private fun previewState(connection: HealthConnection, synced: Boolean = true): HomeState {
    val zone = ZoneId.systemDefault()
    return HomeState(
        today = previewToday,
        userName = "Tomislav",
        connection = connection,
        lastSyncedAt = if (synced) Instant.now().minusSeconds(240) else null,
        steps = 6_840,
        distanceMeters = 4_900.0,
        tiles = if (synced) {
            TodayTiles(
                sleepMinutes = 432,
                sleepStart = "23:40",
                sleepEnd = "06:52",
                heartRate = 58,
                totalCalories = 2_140.0,
                activeCalories = 620.0,
                activeMinutes = 54,
                workouts = 1,
            )
        } else {
            null
        },
        week = if (synced) {
            buildWeekSteps(
                mapOf(previewToday.minusDays(1) to 11_200L, previewToday to 6_840L) +
                    (2L..8L).associate { previewToday.minusDays(it) to 8_400L },
                previewToday,
            )
        } else {
            null
        },
        weight = if (synced) WeeklyWeight(94.1, -0.7) else null,
        recentSessions = if (synced) {
            listOf(
                ExerciseSession(
                    id = "1",
                    title = "Push A",
                    category = ExerciseCategory.Strength,
                    startTime = previewToday.atTime(18, 5).atZone(zone).toInstant(),
                    endTime = previewToday.atTime(19, 29).atZone(zone).toInstant(),
                    sourceApp = "Hevy",
                ),
            )
        } else {
            emptyList()
        },
    )
}

@Composable
private fun HomePreview(state: HomeState) {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeContent(state = state, onAction = {})
        }
    }
}

@Preview(widthDp = 390, heightDp = 1680)
@Composable
private fun HomeContent_default_preview() = HomePreview(previewState(HealthConnection.Connected))

@Preview(widthDp = 390, heightDp = 1680)
@Composable
private fun HomeContent_goal_preview() =
    HomePreview(previewState(HealthConnection.Connected).copy(steps = 10_412, distanceMeters = 7_500.0))

@Preview(widthDp = 390, heightDp = 1340)
@Composable
private fun HomeContent_noAccess_preview() =
    HomePreview(previewState(HealthConnection.NoAccess, synced = false))

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun HomeContent_connecting_preview() =
    HomePreview(previewState(HealthConnection.Connecting, synced = false))

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun HomeContent_denied_preview() =
    HomePreview(previewState(HealthConnection.Denied, synced = false))

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun HomeContent_noApp_preview() =
    HomePreview(previewState(HealthConnection.NoApp, synced = false))

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun HomeContent_syncing_preview() =
    HomePreview(previewState(HealthConnection.Connected, synced = false))

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun HomeContent_refreshing_preview() =
    HomePreview(previewState(HealthConnection.Connected).copy(isRefreshing = true))
//endregion
