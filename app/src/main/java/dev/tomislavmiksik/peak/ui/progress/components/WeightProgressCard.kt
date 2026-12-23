package dev.tomislavmiksik.peak.ui.progress.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.home.components.tabular
import dev.tomislavmiksik.peak.ui.progress.ChartRange
import dev.tomislavmiksik.peak.ui.progress.WeightChartModel
import dev.tomislavmiksik.peak.ui.progress.WeightSummary
import dev.tomislavmiksik.peak.ui.progress.percentText
import dev.tomislavmiksik.peak.ui.progress.signedShownWeightText
import dev.tomislavmiksik.peak.ui.progress.weightText
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate

/**
 * The weight card on Progress (TOM-104, change 0023): the 7-day average with the latest
 * weigh-in, range chips, the chart, and tinted tiles for Change, Per week, To goal and Body fat.
 * Without weigh-ins it asks for one.
 */
@Composable
fun WeightProgressCard(
    weight: WeightSummary?,
    chart: WeightChartModel?,
    unit: WeightUnit,
    today: LocalDate,
    fromHealthConnect: Boolean,
    onSelectRange: (ChartRange) -> Unit,
    onLogWeight: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenHistory: () -> Unit = {},
) {
    // A new range or day starts without a read-out.
    var selected by rememberSaveable(chart?.start, chart?.end) { mutableStateOf<LocalDate?>(null) }
    HomeCard(
        // A tap on the card outside the chart clears the chart's read-out.
        modifier = modifier.pointerInput(Unit) { detectTapGestures { selected = null } },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.progress_weight_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
                    .testTag("progress-weight-title"),
            )
            if (fromHealthConnect) {
                Text(
                    text = stringResource(R.string.progress_source_health_connect),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("progress-weight-source"),
                )
            }
        }
        if (weight == null || chart == null) {
            Text(
                text = stringResource(R.string.progress_weight_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onLogWeight,
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("progress-weight-log"),
            ) { Text(stringResource(R.string.progress_log_weight)) }
        } else {
            WeightHeadline(weight, unit, today)
            RangeChips(chart.range.takeUnless { chart.isCustom }, onSelectRange)
            WeightChart(chart, unit, today, selected, onSelect = { selected = it })
            WeightTiles(weight, chart, unit)
            TextButton(
                onClick = onOpenHistory,
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("progress-weight-history"),
            ) { Text(stringResource(R.string.history_open_weight)) }
        }
    }
}

@Composable
private fun WeightHeadline(weight: WeightSummary, unit: WeightUnit, today: LocalDate) {
    val day = when (weight.latestDate) {
        today -> stringResource(R.string.progress_today)
        today.minusDays(1) -> stringResource(R.string.progress_yesterday)
        else -> localizedDate(weight.latestDate, if (weight.latestDate.year == today.year) "MMMd" else "yMMMd")
    }
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
        Text(
            text = stringResource(R.string.progress_weight_average),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = weightText(weight.averageKg, unit),
            style = MaterialTheme.typography.displaySmall.tabular(),
            modifier = Modifier.testTag("progress-weight-average"),
        )
        Text(
            text = stringResource(R.string.progress_latest, weightText(weight.latestKg, unit), day),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("progress-weight-latest"),
        )
    }
}

@Composable
internal fun RangeChips(range: ChartRange?, onSelect: (ChartRange) -> Unit) {
    val tint = PeakTheme.extendedColors.data.weight
    val ranges = ChartRange.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ranges.forEachIndexed { index, item ->
            val name = rangeName(item)
            SegmentedButton(
                selected = item == range,
                onClick = { onSelect(item) },
                shape = SegmentedButtonDefaults.itemShape(index, ranges.size),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = tint.soft,
                    activeContentColor = tint.onSoft,
                    activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .semantics { contentDescription = name }
                    .testTag("progress-range-${item.tag}"),
            ) { Text(stringResource(item.label)) }
        }
    }
}

private val ChartRange.tag: String
    get() = when (this) {
        ChartRange.MONTH -> "1m"
        ChartRange.QUARTER -> "3m"
        ChartRange.YEAR -> "1y"
        ChartRange.ALL -> "all"
    }

private val ChartRange.label: Int
    get() = when (this) {
        ChartRange.MONTH -> R.string.progress_range_month
        ChartRange.QUARTER -> R.string.progress_range_quarter
        ChartRange.YEAR -> R.string.progress_range_year
        ChartRange.ALL -> R.string.progress_range_all
    }

/**
 * Two tiles a row: Change and Per week in the weight tint, To goal in the goal's, Body fat in
 * its own.
 */
@Composable
private fun WeightTiles(weight: WeightSummary, chart: WeightChartModel, unit: WeightUnit) {
    val colors = PeakTheme.extendedColors.data
    val none = stringResource(R.string.progress_no_value)
    val change = chart.change?.let { signedShownWeightText(it, unit) } ?: none
    val perWeek = chart.perWeek?.let { signedShownWeightText(it, unit) } ?: none
    val changeLabel = stringResource(R.string.progress_tile_change)
    val perWeekLabel = stringResource(R.string.progress_tile_per_week)
    val toGoalLabel = stringResource(R.string.progress_chip_to_goal)
    val bodyFatLabel = stringResource(R.string.progress_chip_body_fat)
    val toGoal = weight.toGoalKg?.let { weightText(it, unit) }
    val bodyFat = weight.bodyFatPercent?.let { percentText(it) }
    val tiles = buildList {
        add(Tile(changeLabel, change, colors.weight, "progress-weight-tile-change"))
        add(Tile(perWeekLabel, perWeek, colors.weight, "progress-weight-tile-per-week"))
        toGoal?.let { add(Tile(toGoalLabel, it, colors.goal, "progress-weight-chip-goal")) }
        bodyFat?.let { add(Tile(bodyFatLabel, it, colors.bodyFat, "progress-weight-chip-body-fat")) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
                row.forEach { TileItem(it, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private class Tile(val label: String, val value: String, val tint: ColorFamily, val tag: String)

/** A label over a value on a soft tint; the value carries `<tag>-value` for the flows. */
@Composable
private fun TileItem(tile: Tile, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(tile.tint.soft)
            .padding(PeakSpacing.md)
            .testTag(tile.tag),
    ) {
        Text(tile.label, style = MaterialTheme.typography.labelMedium, color = tile.tint.onSoft)
        Text(
            tile.value,
            style = MaterialTheme.typography.titleLarge.tabular(),
            color = tile.tint.onSoft,
            modifier = Modifier.testTag("${tile.tag}-value"),
        )
    }
}

//region Previews
private fun previewSummary(daily: Map<LocalDate, Double>, goalKg: Double?, bodyFat: Double?): WeightSummary {
    val average = daily.filterKeys { it > previewToday.minusDays(7) }.values.average()
    return WeightSummary(
        averageKg = average,
        latestKg = daily.values.last(),
        latestDate = daily.keys.last(),
        goalKg = goalKg,
        toGoalKg = goalKg?.let { kotlin.math.abs(average - it) },
        bodyFatPercent = bodyFat,
        daily = daily,
    )
}

@Composable
private fun CardPreview(
    daily: Map<LocalDate, Double>,
    range: ChartRange,
    goalKg: Double? = 92.0,
    bodyFat: Double? = 21.8,
    unit: WeightUnit = WeightUnit.KG,
) = PeakPreview {
    WeightProgressCard(
        weight = previewSummary(daily, goalKg, bodyFat),
        chart = WeightChartModel.build(daily, previewToday, range, unit, goalKg),
        unit = unit,
        today = previewToday,
        fromHealthConnect = true,
        onSelectRange = {},
        onLogWeight = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightProgressCardPreview() = CardPreview(previewDaily, ChartRange.QUARTER)

@PreviewLightDark
@Composable
private fun WeightProgressCardMonthPoundsNoGoalPreview() =
    CardPreview(previewDaily, ChartRange.MONTH, goalKg = null, bodyFat = null, unit = WeightUnit.LBS)

@PreviewLightDark
@Composable
private fun WeightProgressCardOneWeighInPreview() =
    CardPreview(mapOf(previewToday to 94.1), ChartRange.QUARTER, goalKg = 90.0, bodyFat = null)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightProgressCardEmptyPreview() = PeakPreview {
    WeightProgressCard(
        weight = null,
        chart = null,
        unit = WeightUnit.KG,
        today = previewToday,
        fromHealthConnect = true,
        onSelectRange = {},
        onLogWeight = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}
//endregion
