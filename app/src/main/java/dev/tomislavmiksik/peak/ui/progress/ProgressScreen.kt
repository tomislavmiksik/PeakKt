package dev.tomislavmiksik.peak.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.BlockChange
import dev.tomislavmiksik.peak.core.domain.WeightAdvice
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.DateSwitcher
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.MonthCalendarDialog
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakPullRefresh
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.ScreenHeader
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.calculator.CalculatorSavedSnackbar
import dev.tomislavmiksik.peak.ui.progress.components.MeasurementsCard
import dev.tomislavmiksik.peak.ui.progress.components.NewMeasurementSheet
import dev.tomislavmiksik.peak.ui.progress.components.WeightAdviceBanner
import dev.tomislavmiksik.peak.ui.progress.components.WeightProgressCard
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

/** The Progress tab: weight, body fat and body measurements (TOM-104, TOM-113). */
@Composable
fun ProgressScreen(
    modifier: Modifier = Modifier,
    scrollToTop: Boolean = false,
    onScrolledToTop: () -> Unit = {},
    onAdjustBlocks: (BlockChange) -> Unit = {},
    viewModel: ProgressViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    LifecycleResumeEffect(viewModel) {
        viewModel.trySendAction(ProgressAction.Resumed)
        onPauseOrDispose { }
    }

    EventsEffect(viewModel) { event ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                is ProgressEvent.ShowSaved -> {
                    // Health Connect refused the write: a note, not an error; the entry is saved.
                    val refused = event.result.healthConnect == HealthConnectWrite.Refused
                    val message = if (refused) {
                        R.string.progress_snackbar_saved_in_peak
                    } else {
                        R.string.progress_snackbar_saved
                    }
                    val result = snackbarHostState.showSnackbar(
                        ToneSnackbarVisuals(
                            message = resources.getString(message),
                            tone = if (refused) SnackbarTone.Neutral else SnackbarTone.Success,
                            actionLabel = resources.getString(R.string.progress_undo),
                        ),
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.trySendAction(ProgressAction.Undo(event.result.undo))
                    }
                }

                ProgressEvent.ShowSaveFailed -> snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(
                        resources.getString(R.string.progress_snackbar_save_failed),
                        SnackbarTone.Error,
                    ),
                )

                ProgressEvent.ShowSyncFailed -> {
                    val result = snackbarHostState.showSnackbar(
                        ToneSnackbarVisuals(
                            message = resources.getString(R.string.progress_snackbar_sync_failed),
                            tone = SnackbarTone.Error,
                            actionLabel = resources.getString(R.string.common_retry),
                        ),
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.trySendAction(ProgressAction.Refresh)
                }
            }
        }
    }

    CalculatorSavedSnackbar(snackbarHostState)

    ProgressContent(
        state = state,
        onAction = viewModel::trySendAction,
        onAdjustBlocks = onAdjustBlocks,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        scrollToTop = scrollToTop,
        onScrolledToTop = onScrolledToTop,
    )
}

@Composable
private fun ProgressContent(
    state: ProgressState,
    onAction: (ProgressAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    scrollToTop: Boolean = false,
    onScrolledToTop: () -> Unit = {},
    onAdjustBlocks: (BlockChange) -> Unit = {},
) {
    val listState = rememberLazyListState()
    // Opened from Home's weight card: show the weight card's headline, not the restored position.
    LaunchedEffect(scrollToTop) {
        if (scrollToTop) {
            listState.scrollToItem(0)
            onScrolledToTop()
        }
    }
    val fabExpanded by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }
    val newMeasurement = stringResource(R.string.progress_new_measurement)
    val loaded = !state.isLoading && !state.isError && !state.isFirstDay
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // The app's scaffold already handles the bars; this one places the FAB and snackbar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { PeakSnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (loaded) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(ProgressAction.OpenSheet(MeasurementField.Weight)) },
                    expanded = fabExpanded,
                    icon = { Icon(Icons.Default.Add, contentDescription = newMeasurement.takeUnless { fabExpanded }) },
                    text = { Text(newMeasurement) },
                    modifier = Modifier.testTag("progress-new-measurement"),
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            ScreenHeader(title = stringResource(R.string.progress_title))
            if (loaded) {
                DateSwitcher(
                    date = state.date,
                    today = state.today,
                    onDateChange = { onAction(ProgressAction.SelectDate(it)) },
                    onOpenCalendar = { calendarOpen = true },
                    tag = "progress",
                    modifier = Modifier.padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.xs),
                )
            }
            PeakPullRefresh(
                isRefreshing = state.isRefreshing,
                onRefresh = { onAction(ProgressAction.Refresh) },
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    state.isLoading -> Unit
                    state.isError -> EmptyState(
                        title = stringResource(R.string.progress_error_title),
                        body = stringResource(R.string.progress_error_body),
                        primaryAction = EmptyStateAction(stringResource(R.string.common_retry)) {
                            onAction(ProgressAction.Retry)
                        },
                    )

                    state.isFirstDay -> EmptyState(
                        title = stringResource(R.string.progress_first_title),
                        body = stringResource(R.string.progress_first_body),
                        primaryAction = EmptyStateAction(stringResource(R.string.progress_log_first)) {
                            onAction(ProgressAction.OpenSheet(MeasurementField.Weight))
                        },
                        secondaryAction = EmptyStateAction(stringResource(R.string.progress_add_measurements)) {
                            onAction(ProgressAction.OpenSheet(MeasurementField.Waist))
                        },
                    )

                    else -> ProgressList(state, onAction, onAdjustBlocks, listState)
                }
            }
        }
    }
    state.draft?.let { NewMeasurementSheet(it, healthConnect = state.isConnected, onAction = onAction) }
    if (calendarOpen && loaded) {
        MonthCalendarDialog(
            selected = state.date,
            today = state.today,
            loggedDays = state.loggedDays,
            onSelect = {
                calendarOpen = false
                onAction(ProgressAction.SelectDate(it))
            },
            onDismiss = { calendarOpen = false },
            onSelectRange = { start, end ->
                calendarOpen = false
                onAction(ProgressAction.SelectCustomRange(start, end))
            },
        )
    }
}

@Composable
private fun ProgressList(
    state: ProgressState,
    onAction: (ProgressAction) -> Unit,
    onAdjustBlocks: (BlockChange) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
) {
    val data = state.data ?: return
    val horizontal = Modifier.padding(horizontal = PeakSpacing.lg)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        // Room under the last card for the New measurement button.
        contentPadding = PaddingValues(top = PeakSpacing.sm, bottom = PeakSpacing.xxxl * 2),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        item(key = "weight") {
            WeightProgressCard(
                weight = data.weight,
                chart = state.chart,
                unit = state.units.weight,
                today = state.today,
                fromHealthConnect = state.isConnected,
                onSelectRange = { onAction(ProgressAction.SelectRange(it)) },
                onLogWeight = { onAction(ProgressAction.OpenSheet(MeasurementField.Weight)) },
                modifier = horizontal,
            )
        }
        state.advice?.let { advice ->
            item(key = "advice") {
                WeightAdviceBanner(advice, state.tracking, modifier = horizontal, onAdjust = onAdjustBlocks)
            }
        }
        item(key = "measurements") {
            MeasurementsCard(
                lengths = data.lengths,
                unit = state.units.length,
                onAdd = { onAction(ProgressAction.OpenSheet(MeasurementField.Waist)) },
                modifier = horizontal,
            )
        }
    }
}

//region Previews
private val previewToday = LocalDate.of(2026, 12, 19)

private fun previewEntry(daysAgo: Long, type: MeasurementType, value: Float) = Measurement(
    date = previewToday.minusDays(daysAgo),
    timestamp = Instant.parse("2026-12-19T07:00:00Z").minusSeconds(daysAgo * 86_400),
    type = type,
    value = value,
)

private val previewNoise = listOf(0.4f, -0.3f, 0.1f, 0.6f, -0.5f, 0.2f, -0.1f)

private val previewMeasurements = (0L..92L).filter { it % 7 != 3L && it % 11 != 5L }
    .map { previewEntry(it, MeasurementType.WEIGHT, 94.0f + it * 0.039f + previewNoise[(it % 7).toInt()]) } +
    listOf(
        previewEntry(0, MeasurementType.BODY_FAT, 21.8f),
        previewEntry(42, MeasurementType.WAIST, 99f),
        previewEntry(28, MeasurementType.WAIST, 97.5f),
        previewEntry(14, MeasurementType.WAIST, 95.5f),
        previewEntry(0, MeasurementType.WAIST, 94f),
        previewEntry(28, MeasurementType.CHEST, 109.5f),
        previewEntry(14, MeasurementType.CHEST, 109f),
        previewEntry(0, MeasurementType.CHEST, 108f),
        previewEntry(28, MeasurementType.ARMS, 37f),
        previewEntry(0, MeasurementType.ARMS, 37.5f),
    )

private val previewLoaded = ProgressState(
    today = previewToday,
    isLoading = false,
    data = buildProgress(previewMeasurements, previewToday, goalKg = 92.0),
    isConnected = true,
    loggedDays = previewMeasurements.mapTo(HashSet()) { it.date },
).withChart()

/** Ten days back: everything as of that day. */
private val previewEarlierDay = previewToday.minusDays(10).let { day ->
    previewLoaded.copy(
        date = day,
        data = buildProgress(previewMeasurements.filter { it.date <= day }, day, goalKg = 92.0),
    ).withChart()
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ProgressLoadedPreview() = PeakPreview { ProgressContent(previewLoaded, onAction = {}) }

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ProgressFirstDayPreview() = PeakPreview {
    ProgressContent(
        ProgressState(
            today = previewToday,
            isLoading = false,
            data = buildProgress(emptyList(), previewToday, null),
        ),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun ProgressAdvicePreview() = PeakPreview {
    ProgressContent(previewLoaded.copy(advice = WeightAdvice.OnTrack), onAction = {})
}

@PreviewLightDark
@Composable
private fun ProgressEarlierDayPreview() = PeakPreview { ProgressContent(previewEarlierDay, onAction = {}) }

@PreviewLightDark
@Composable
private fun ProgressRefreshingPreview() = PeakPreview {
    ProgressContent(previewLoaded.copy(isRefreshing = true), onAction = {})
}

@PreviewLightDark
@Composable
private fun ProgressErrorPreview() = PeakPreview {
    ProgressContent(ProgressState(today = previewToday, isLoading = false, isError = true), onAction = {})
}
//endregion
