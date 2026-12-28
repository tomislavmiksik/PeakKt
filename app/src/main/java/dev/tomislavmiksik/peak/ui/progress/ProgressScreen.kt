package dev.tomislavmiksik.peak.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakPullRefresh
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.PeriodPicker
import dev.tomislavmiksik.peak.ui.base.components.ScreenHeader
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.calculator.CalculatorSavedSnackbar
import dev.tomislavmiksik.peak.ui.progress.components.MeasurementsCard
import dev.tomislavmiksik.peak.ui.progress.components.NewMeasurementSheet
import dev.tomislavmiksik.peak.ui.progress.components.WeightAdviceBanner
import dev.tomislavmiksik.peak.ui.progress.components.WeightProgressCard
import dev.tomislavmiksik.peak.ui.progress.photos.PhotoSheets
import dev.tomislavmiksik.peak.ui.progress.photos.PhotosContent
import dev.tomislavmiksik.peak.ui.progress.photos.PhotosEffects
import dev.tomislavmiksik.peak.ui.progress.photos.PhotosTab
import dev.tomislavmiksik.peak.ui.progress.photos.ProgressPhotosAction
import dev.tomislavmiksik.peak.ui.progress.photos.ProgressPhotosState
import dev.tomislavmiksik.peak.ui.progress.photos.ProgressPhotosViewModel
import dev.tomislavmiksik.peak.ui.progress.photos.previewPhoto
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

/** The Progress tab: weight, body fat and body measurements, and progress photos (TOM-104, TOM-113). */
@Composable
fun ProgressScreen(
    modifier: Modifier = Modifier,
    scrollToTop: Boolean = false,
    onScrolledToTop: () -> Unit = {},
    onAdjustBlocks: (BlockChange) -> Unit = {},
    onComparePhotos: (PhotoAngle) -> Unit = {},
    onOpenHistory: (ProgressHistory) -> Unit = {},
    logWeight: Boolean = false,
    onLogWeightOpened: () -> Unit = {},
    viewModel: ProgressViewModel = hiltViewModel(),
    photosViewModel: ProgressPhotosViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val photosState by photosViewModel.stateFlow.collectAsStateWithLifecycle()
    val pagerState = rememberProgressPagerState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    LifecycleResumeEffect(viewModel) {
        viewModel.trySendAction(ProgressAction.Resumed)
        onPauseOrDispose { }
    }

    // Opened from Home's weight card: the weight card, not the photos left open last time.
    LaunchedEffect(scrollToTop) {
        if (scrollToTop) pagerState.requestScrollToPage(ProgressTab.Measurements.ordinal)
    }

    // Log weight on Weight history: New measurement on today.
    LaunchedEffect(logWeight) {
        if (logWeight) {
            pagerState.requestScrollToPage(ProgressTab.Measurements.ordinal)
            viewModel.trySendAction(ProgressAction.LogWeightToday)
            onLogWeightOpened()
        }
    }

    EventsEffect(viewModel) { event ->
        if (event == ProgressEvent.ShowMeasurements) {
            pagerState.requestScrollToPage(ProgressTab.Measurements.ordinal)
            return@EventsEffect
        }
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                ProgressEvent.ShowMeasurements -> Unit
                is ProgressEvent.ShowSaved -> {
                    // Health Connect refused the write: a note, not an error; the entry is saved.
                    val refused = event.saved.measurements?.healthConnect == HealthConnectWrite.Refused
                    val message = when {
                        refused -> R.string.progress_snackbar_saved_in_peak
                        event.saved.measurements != null -> R.string.progress_snackbar_saved
                        event.saved.photoIds.size == 1 -> R.string.photos_added
                        else -> R.string.photos_added_several
                    }
                    val result = snackbarHostState.showSnackbar(
                        ToneSnackbarVisuals(
                            message = resources.getString(message),
                            tone = if (refused) SnackbarTone.Neutral else SnackbarTone.Success,
                            actionLabel = resources.getString(R.string.progress_undo),
                        ),
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.trySendAction(ProgressAction.Undo(event.saved))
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

    PhotosEffects(photosViewModel, snackbarHostState, onSheetPhoto = viewModel::trySendAction)
    CalculatorSavedSnackbar(snackbarHostState)

    ProgressContent(
        state = state,
        onAction = viewModel::trySendAction,
        onAdjustBlocks = onAdjustBlocks,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        scrollToTop = scrollToTop,
        onScrolledToTop = onScrolledToTop,
        pagerState = pagerState,
        photos = photosState,
        onPhotosAction = photosViewModel::trySendAction,
        onComparePhotos = onComparePhotos,
        onOpenHistory = onOpenHistory,
    )
}

/** The history screens Progress's cards open. */
enum class ProgressHistory { Weight, Measurements }

/** Progress's two pages, in the order of its tabs. */
private enum class ProgressTab(val label: Int) {
    Measurements(R.string.progress_measurements_title),
    Photos(R.string.photos_tab),
}

@Composable
private fun rememberProgressPagerState(initial: ProgressTab = ProgressTab.Measurements) =
    rememberPagerState(initialPage = initial.ordinal) { ProgressTab.entries.size }

@Composable
private fun ProgressContent(
    state: ProgressState,
    onAction: (ProgressAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    scrollToTop: Boolean = false,
    onScrolledToTop: () -> Unit = {},
    onAdjustBlocks: (BlockChange) -> Unit = {},
    pagerState: PagerState = rememberProgressPagerState(),
    photos: ProgressPhotosState = ProgressPhotosState(state.today),
    onPhotosAction: (ProgressPhotosAction) -> Unit = {},
    onComparePhotos: (PhotoAngle) -> Unit = {},
    onOpenHistory: (ProgressHistory) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    // Opened from Home's weight card: show the weight card's headline, not the restored position.
    LaunchedEffect(scrollToTop) {
        if (scrollToTop) {
            listState.scrollToItem(0)
            onScrolledToTop()
        }
    }
    val tab = ProgressTab.entries[pagerState.currentPage]
    val loaded = !state.isLoading && !state.isError && !state.isFirstDay
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // The app's scaffold already handles the bars; this one places the FAB and snackbar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { PeakSnackbarHost(snackbarHostState) },
        floatingActionButton = {
            when {
                tab == ProgressTab.Measurements && loaded -> ProgressFab(
                    label = stringResource(R.string.progress_new_measurement),
                    icon = Icons.Default.Add,
                    atTop = {
                        listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                    },
                    tag = "progress-new-measurement",
                    onClick = { onAction(ProgressAction.OpenSheet(MeasurementField.Weight)) },
                )

                tab == ProgressTab.Photos && photos.hasGrid -> ProgressFab(
                    label = stringResource(R.string.photos_add),
                    icon = Icons.Outlined.PhotoCamera,
                    atTop = {
                        gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                    },
                    tag = "photos-add",
                    onClick = { onPhotosAction(ProgressPhotosAction.AddClick) },
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            ScreenHeader(title = stringResource(R.string.progress_title))
            ProgressTabRow(tab, pagerState)
            // The weight chart takes its own sideways drags; any other one turns the page.
            HorizontalPager(pagerState, Modifier.fillMaxSize()) { page ->
                when (ProgressTab.entries[page]) {
                    ProgressTab.Measurements -> Column(Modifier.fillMaxSize()) {
                        if (loaded) {
                            PeriodPicker(
                                selection = state.selection,
                                today = state.today,
                                onSelect = { onAction(ProgressAction.SelectPeriod(it)) },
                                tag = "progress",
                                choices = PROGRESS_PERIODS,
                                loggedDays = state.loggedDays,
                                modifier = Modifier
                                    .padding(horizontal = PeakSpacing.lg)
                                    .padding(top = PeakSpacing.sm, bottom = PeakSpacing.xs),
                            )
                        }
                        MeasurementsTab(state, onAction, onAdjustBlocks, onOpenHistory, listState, photos.hasPhotos)
                    }

                    ProgressTab.Photos -> PhotosTab(
                        state = photos,
                        onAction = onPhotosAction,
                        modifier = Modifier.fillMaxSize(),
                        gridState = gridState,
                        onCompare = { onComparePhotos(photos.angle) },
                    )
                }
            }
        }
    }
    PhotoSheets(photos, onPhotosAction)
    state.draft?.let {
        NewMeasurementSheet(
            draft = it,
            today = state.today,
            loggedDays = state.loggedDays,
            healthConnect = state.isConnected,
            onAction = onAction,
            draftingAngle = photos.draftingAngle,
            onAddPhoto = { angle, fromCamera ->
                onPhotosAction(ProgressPhotosAction.AddToSheet(angle, fromCamera))
            },
        )
    }
}

private val PROGRESS_PERIODS =
    listOf(Period.LastMonth, Period.LastQuarter, Period.LastYear, Period.All, Period.Custom)

/** Measurements and Photos under the title; the line follows the page [pagerState] shows. */
@Composable
private fun ProgressTabRow(selected: ProgressTab, pagerState: PagerState) {
    val scope = rememberCoroutineScope()
    PrimaryTabRow(
        selectedTabIndex = selected.ordinal,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        ProgressTab.entries.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { scope.launch { pagerState.animateScrollToPage(tab.ordinal) } },
                text = { Text(stringResource(tab.label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("progress-tab-${tab.ordinal}"),
            )
        }
    }
}

/** The Measurements tab under the date: the cards, or loading, an error or the first day. */
@Composable
private fun MeasurementsTab(
    state: ProgressState,
    onAction: (ProgressAction) -> Unit,
    onAdjustBlocks: (BlockChange) -> Unit,
    onOpenHistory: (ProgressHistory) -> Unit,
    listState: LazyListState,
    hasPhotos: Boolean,
) {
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

            else -> ProgressList(state, onAction, onAdjustBlocks, onOpenHistory, listState, hasPhotos)
        }
    }
}

/** Progress's floating button; shrinks to its icon once the list scrolls. */
@Composable
private fun ProgressFab(
    label: String,
    icon: ImageVector,
    atTop: () -> Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val expanded by remember { derivedStateOf(atTop) }
    ExtendedFloatingActionButton(
        onClick = onClick,
        expanded = expanded,
        icon = { Icon(icon, contentDescription = label.takeUnless { expanded }) },
        text = { Text(label) },
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun ProgressList(
    state: ProgressState,
    onAction: (ProgressAction) -> Unit,
    onAdjustBlocks: (BlockChange) -> Unit,
    onOpenHistory: (ProgressHistory) -> Unit,
    listState: LazyListState,
    hasPhotos: Boolean,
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
                onLogWeight = { onAction(ProgressAction.OpenSheet(MeasurementField.Weight)) },
                modifier = horizontal,
                onOpenHistory = { onOpenHistory(ProgressHistory.Weight) },
                startsLater = data.weightStartsLater,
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
                onOpenHistory = { onOpenHistory(ProgressHistory.Measurements) },
                hasPhotos = hasPhotos,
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
    data = buildProgress(
        previewMeasurements,
        PeriodSelection(Period.LastQuarter, previewToday).range(),
        goalKg = 92.0,
    ),
    isConnected = true,
    loggedDays = previewMeasurements.mapTo(HashSet()) { it.date },
).withChart()

/** A month that ended ten days ago: everything as of that day. */
private val previewEarlier = PeriodSelection(Period.LastMonth, previewToday.minusDays(10)).let {
    previewLoaded.copy(
        selection = it,
        data = buildProgress(previewMeasurements, it.range(), goalKg = 92.0),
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
            data = buildProgress(emptyList(), DayRange(previewToday, previewToday), null),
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
private fun ProgressEarlierPeriodPreview() = PeakPreview { ProgressContent(previewEarlier, onAction = {}) }

@PreviewLightDark
@Composable
private fun ProgressRefreshingPreview() = PeakPreview {
    ProgressContent(previewLoaded.copy(isRefreshing = true), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ProgressPhotosPreview() = PeakPreview {
    ProgressContent(
        previewLoaded,
        onAction = {},
        pagerState = rememberProgressPagerState(ProgressTab.Photos),
        photos = ProgressPhotosState(
            today = previewToday,
            content = PhotosContent.Loaded(listOf(previewPhoto(2, 13), previewPhoto(1, 34))),
        ),
    )
}

@PreviewLightDark
@Composable
private fun ProgressErrorPreview() = PeakPreview {
    ProgressContent(ProgressState(today = previewToday, isLoading = false, isError = true), onAction = {})
}
//endregion
