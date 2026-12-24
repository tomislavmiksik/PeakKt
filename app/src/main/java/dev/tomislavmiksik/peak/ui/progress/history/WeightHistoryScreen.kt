package dev.tomislavmiksik.peak.ui.progress.history

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.home.components.tabular
import dev.tomislavmiksik.peak.ui.progress.ChartRange
import dev.tomislavmiksik.peak.ui.progress.ProgressFormat
import dev.tomislavmiksik.peak.ui.progress.components.RangeChips
import dev.tomislavmiksik.peak.ui.progress.components.WeightChart
import dev.tomislavmiksik.peak.ui.progress.shownWeightText
import dev.tomislavmiksik.peak.ui.progress.signedShownWeightText
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate

/** Weight history (TOM-113), from Progress's weight card. */
@Composable
fun WeightHistoryScreen(
    onBack: () -> Unit,
    onLogWeight: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WeightHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    WeightHistoryContent(state, viewModel::trySendAction, onBack, onLogWeight, modifier)
}

@Composable
private fun WeightHistoryContent(
    state: WeightHistoryState,
    onAction: (WeightHistoryAction) -> Unit,
    onBack: () -> Unit,
    onLogWeight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }
    val logWeight = stringResource(R.string.progress_log_weight)
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // The app's scaffold already handles the bars; this one only places the button.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (!state.isLoading && !state.isError) {
                ExtendedFloatingActionButton(
                    onClick = onLogWeight,
                    expanded = fabExpanded,
                    icon = { Icon(Icons.Default.Add, contentDescription = logWeight.takeUnless { fabExpanded }) },
                    text = { Text(logWeight) },
                    modifier = Modifier.testTag("weight-history-log"),
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding(),
        ) {
            HistoryHeader(
                title = stringResource(R.string.progress_weight_title),
                subtitle = stringResource(R.string.progress_weight_average),
                onBack = onBack,
            )
            when {
                state.isLoading -> Unit
                state.isError -> EmptyState(
                    title = stringResource(R.string.progress_error_title),
                    body = stringResource(R.string.progress_error_body),
                    primaryAction = EmptyStateAction(stringResource(R.string.common_retry)) {
                        onAction(WeightHistoryAction.Retry)
                    },
                )

                state.history == null -> Text(
                    text = stringResource(R.string.progress_weight_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(PeakSpacing.lg),
                )

                else -> LazyColumn(
                    state = listState,
                    // Room under the last week for the Log weight button.
                    contentPadding = PaddingValues(
                        start = PeakSpacing.lg,
                        end = PeakSpacing.lg,
                        top = PeakSpacing.md,
                        bottom = PeakSpacing.xxxl * 2,
                    ),
                    verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "card") {
                        HistoryCard(state.history, state.unit, state.today) {
                            onAction(WeightHistoryAction.SelectRange(it))
                        }
                    }
                    if (state.history.weeks.isNotEmpty()) {
                        item(key = "weeks") { SectionTitle(stringResource(R.string.history_weeks)) }
                    }
                    items(state.history.weeks, key = { it.monday.toString() }) { WeekCard(it, state.unit) }
                }
            }
        }
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(top = PeakSpacing.sm)
            .semantics { heading() },
    )
}

@Composable
private fun HistoryCard(
    history: WeightHistory,
    unit: WeightUnit,
    today: LocalDate,
    onSelectRange: (ChartRange) -> Unit,
) {
    val chart = history.chart
    var selected by rememberSaveable(chart.start, chart.end) { mutableStateOf<LocalDate?>(null) }
    val since = history.since
    val change = chart.change
    HomeCard {
        HistoryHeadline(
            value = shownWeightText(history.average, unit),
            change = if (change != null && since != null) {
                stringResource(R.string.history_since, signedShownWeightText(change, unit), sinceDay(since, today))
            } else {
                null
            },
            valueTag = "weight-history-average",
            changeTag = "weight-history-change",
        )
        RangeChips(chart.range, onSelectRange)
        WeightChart(chart, unit, today, selected, onSelect = { selected = it })
        Tiles(history, unit)
    }
}

/** "Oct 6", with the year for a day of another year. */
@Composable
internal fun sinceDay(day: LocalDate, today: LocalDate): String =
    localizedDate(day, if (day.year == today.year) "MMMd" else "yMMMd")

@Composable
private fun Tiles(history: WeightHistory, unit: WeightUnit) {
    val data = PeakTheme.extendedColors.data
    val none = stringResource(R.string.progress_no_value)
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier.height(IntrinsicSize.Min),
    ) {
        Tile(
            label = stringResource(R.string.history_pace),
            value = history.pacePercent?.let {
                stringResource(R.string.history_pace_value, ProgressFormat.signed(it))
            } ?: none,
            tint = data.weight,
            tag = "weight-history-pace",
            modifier = Modifier.weight(1f),
        )
        Tile(
            label = stringResource(R.string.progress_chip_to_goal),
            value = history.toGoal?.let { shownWeightText(it, unit) } ?: none,
            tint = data.goal,
            tag = "weight-history-to-goal",
            modifier = Modifier.weight(1f),
        )
        Tile(
            label = stringResource(R.string.history_goal_date),
            value = history.goalDate?.let { localizedDate(it, "yMMM") } ?: none,
            tint = data.goal,
            tag = "weight-history-goal-date",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Tile(label: String, value: String, tint: ColorFamily, tag: String, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
        modifier = modifier
            .fillMaxHeight()
            .clip(MaterialTheme.shapes.large)
            .background(tint.soft)
            .padding(PeakSpacing.md),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint.onSoft)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = tint.onSoft,
            modifier = Modifier.testTag(tag),
        )
    }
}

/** A week's average with the change from the week before; a tap shows its weigh-ins. */
@Composable
private fun WeekCard(week: WeightWeek, unit: WeightUnit, initiallyOpen: Boolean = false) {
    var isOpen by rememberSaveable { mutableStateOf(initiallyOpen) }
    val tag = "weight-week-${week.year}-${week.number}"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .animateContentSize(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { isOpen = !isOpen }
                .heightIn(min = PeakSpacing.touchTarget)
                .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.md)
                .testTag(tag),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
                Text(stringResource(R.string.history_week, week.number), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = weekInfo(week),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("$tag-info"),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = shownWeightText(week.average, unit),
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    modifier = Modifier.testTag("$tag-average"),
                )
                week.change?.let {
                    Text(
                        text = ProgressFormat.signed(it),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("$tag-change"),
                    )
                }
            }
            Icon(
                imageVector = if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = stringResource(
                    if (isOpen) R.string.history_week_hide else R.string.history_week_show,
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isOpen) WeekDays(week, unit)
    }
}

@Composable
private fun WeekDays(week: WeightWeek, unit: WeightUnit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier.padding(start = PeakSpacing.lg, end = PeakSpacing.lg, bottom = PeakSpacing.lg),
    ) {
        week.days.forEach { (day, weight) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
            ) {
                Text(
                    text = localizedDate(day, "EEEMMMd"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = shownWeightText(weight, unit),
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    modifier = Modifier.testTag("weight-day-$day"),
                )
            }
        }
    }
}

/** "5 weigh-ins · 93.6 – 94.5", or just the count for one. */
@Composable
private fun weekInfo(week: WeightWeek): String {
    val count = pluralStringResource(R.plurals.hevy_weigh_ins, week.days.size, week.days.size)
    if (week.days.size == 1) return count
    return stringResource(
        R.string.history_week_info,
        count,
        ProgressFormat.decimal(week.lowest),
        ProgressFormat.decimal(week.highest),
    )
}

//region Previews
private val previewToday = LocalDate.of(2026, 12, 19)

private val previewDaily = (90L downTo 0L).filter { it % 7 != 3L }
    .associate { previewToday.minusDays(it) to 94.0 + it * 0.039 + (it % 5) * 0.12 }

private val previewState = WeightHistoryState(
    today = previewToday,
    isLoading = false,
    history = WeightHistory.build(
        previewDaily, previewToday, ChartRange.QUARTER, WeightUnit.KG, 90.0,
    ),
)

@Composable
private fun HistoryPreview(state: WeightHistoryState) = PeakPreview {
    WeightHistoryContent(state, onAction = {}, onBack = {}, onLogWeight = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightHistoryPreview() = HistoryPreview(previewState)

@PreviewLightDark
@Composable
private fun WeightHistoryOneWeighInPreview() = HistoryPreview(
    previewState.copy(
        history = WeightHistory.build(
            mapOf(previewToday to 94.1),
            previewToday,
            ChartRange.QUARTER,
            WeightUnit.KG,
            null,
        ),
    ),
)

@PreviewLightDark
@Composable
private fun WeightHistoryErrorPreview() = HistoryPreview(previewState.copy(isError = true))

@PreviewLightDark
@Composable
private fun WeightHistoryEmptyPreview() = HistoryPreview(previewState.copy(history = null))

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeekOpenPreview() = PeakPreview {
    WeekCard(requireNotNull(previewState.history).weeks.first(), WeightUnit.KG, initiallyOpen = true)
}
//endregion
