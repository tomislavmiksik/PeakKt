package dev.tomislavmiksik.peak.ui.progress.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.base.localizedDateFormat
import dev.tomislavmiksik.peak.ui.progress.ChartPoint
import dev.tomislavmiksik.peak.ui.progress.ChartRange
import dev.tomislavmiksik.peak.ui.progress.DateLabelStyle
import dev.tomislavmiksik.peak.ui.progress.GoalPlacement
import dev.tomislavmiksik.peak.ui.progress.ProgressFormat
import dev.tomislavmiksik.peak.ui.progress.WeightChartModel
import dev.tomislavmiksik.peak.ui.progress.shownWeightText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate

/**
 * The weight chart (TOM-104, change 0023): daily weigh-ins as faint points, the 7-day average
 * as a smooth line with a soft wash under it, the goal dashed, a weight axis on the right and
 * dates below. Tapping or dragging picks a day, which the line above reads out; [selected] is
 * hoisted so a tap elsewhere on the card can clear it. TalkBack reads a summary instead.
 */
@Composable
fun WeightChart(
    model: WeightChartModel,
    unit: WeightUnit,
    today: LocalDate,
    selected: LocalDate?,
    onSelect: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val point = model.points.firstOrNull { it.date == selected }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        Text(
            text = if (point != null) selectionText(point, unit, today) else rangeText(model),
            style = MaterialTheme.typography.labelLarge,
            color = if (point != null) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.testTag("progress-chart-selection"),
        )
        if (model.isEmpty) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(CHART_ASPECT_RATIO),
            ) {
                Text(
                    text = emptyText(model),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("progress-chart-empty"),
                )
            }
        } else {
            ChartCanvas(model, unit, point, onSelect, summaryText(model, unit))
        }
        if (model.isThin) {
            Text(
                text = stringResource(R.string.progress_chart_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("progress-chart-hint"),
            )
        }
        Legend(model, unit)
    }
}

@Composable
private fun ChartCanvas(
    model: WeightChartModel,
    unit: WeightUnit,
    selected: ChartPoint?,
    onSelect: (LocalDate?) -> Unit,
    description: String,
) {
    val colors = PeakTheme.extendedColors.data
    val style = ChartStyle(
        line = colors.weight.color,
        goal = colors.goal.color,
        grid = MaterialTheme.colorScheme.outlineVariant,
        guide = MaterialTheme.colorScheme.onSurfaceVariant,
        ring = MaterialTheme.colorScheme.surfaceContainerLowest,
        label = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
        goalLabel = MaterialTheme.typography.labelSmall.copy(color = colors.goal.color),
        trendWidth = dimensionResource(R.dimen.progress_chart_trend_width),
        pointRadius = dimensionResource(R.dimen.progress_chart_point_radius),
        selectedRadius = dimensionResource(R.dimen.progress_chart_selected_radius),
        hairline = dimensionResource(R.dimen.border_width_sm),
        dash = dimensionResource(R.dimen.home_chart_dash),
        gap = PeakSpacing.sm,
    )
    val measurer = rememberTextMeasurer()
    val yLabels = model.yTicks.map { ProgressFormat.decimal(it) }
    val xFormat = localizedDateFormat(model.xLabelStyle.skeleton)
    val xLabels = model.xTicks.map { it.format(xFormat) }
    val goalText = model.goal?.let {
        when (model.goalPlacement) {
            GoalPlacement.BELOW -> stringResource(R.string.progress_chart_goal_below, shownWeightText(it, unit))
            GoalPlacement.ABOVE -> stringResource(R.string.progress_chart_goal_above, shownWeightText(it, unit))
            else -> null
        }
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(CHART_ASPECT_RATIO)
            .semantics { contentDescription = description }
            .testTag("progress-weight-chart")
            .pointerInput(model) {
                detectTapGestures { offset ->
                    val plot = plotWidth(size.width.toFloat(), measurer, yLabels, style)
                    onSelect(model.nearest(offset.x / plot)?.date)
                }
            }
            .pointerInput(model) {
                detectHorizontalDragGestures { change, _ ->
                    val plot = plotWidth(size.width.toFloat(), measurer, yLabels, style)
                    onSelect(model.nearest(change.position.x / plot)?.date)
                }
            },
    ) {
        val plotRight = plotWidth(size.width, measurer, yLabels, style)
        val xLabelHeight = measurer.measure("0", style.label).size.height
        val top = xLabelHeight / 2f
        val bottom = size.height - xLabelHeight - style.gap.toPx()
        val plot = Plot(0f, top, plotRight, bottom, model)

        drawGrid(model, plot, measurer, yLabels, style)
        drawDates(model, plot, measurer, xLabels, style)
        drawGoal(model, plot, measurer, goalText, style)
        drawTrend(model, plot, style)
        model.points.forEach { p ->
            drawCircle(
                color = style.line.copy(alpha = if (model.isThin) 1f else POINT_ALPHA),
                radius = style.pointRadius.toPx(),
                center = plot.at(p.date, p.value),
            )
        }
        selected?.let { p ->
            val at = plot.at(p.date, p.value)
            drawLine(
                color = style.guide.copy(alpha = GUIDE_ALPHA),
                start = Offset(at.x, plot.top),
                end = Offset(at.x, plot.bottom),
                strokeWidth = style.hairline.toPx(),
            )
            drawCircle(style.ring, radius = style.selectedRadius.toPx(), center = at)
            drawCircle(style.line, radius = style.selectedRadius.toPx() - style.hairline.toPx() * 2, center = at)
        }
    }
}

/** Colours, type and line weights of the chart, all from the theme: a plain holder, so many values. */
@Suppress("LongParameterList")
private class ChartStyle(
    val line: Color,
    val goal: Color,
    val grid: Color,
    val guide: Color,
    val ring: Color,
    val label: TextStyle,
    val goalLabel: TextStyle,
    val trendWidth: Dp,
    val pointRadius: Dp,
    val selectedRadius: Dp,
    val hairline: Dp,
    val dash: Dp,
    val gap: Dp,
)

/** The drawing area left of the weight labels and above the dates. */
private class Plot(val left: Float, val top: Float, val right: Float, val bottom: Float, val model: WeightChartModel) {
    fun x(date: LocalDate) = left + model.xFraction(date) * (right - left)
    fun y(value: Double) = bottom - model.yFraction(value) * (bottom - top)
    fun at(date: LocalDate, value: Double) = Offset(x(date), y(value))
}

private fun androidx.compose.ui.unit.Density.plotWidth(
    width: Float,
    measurer: TextMeasurer,
    yLabels: List<String>,
    style: ChartStyle,
): Float {
    val widest = yLabels.maxOfOrNull { measurer.measure(it, style.label).size.width } ?: 0
    return width - widest - style.gap.toPx()
}

private fun DrawScope.drawGrid(
    model: WeightChartModel,
    plot: Plot,
    measurer: TextMeasurer,
    labels: List<String>,
    style: ChartStyle,
) {
    model.yTicks.forEachIndexed { index, tick ->
        val y = plot.y(tick)
        drawLine(
            color = style.grid.copy(alpha = GRID_ALPHA),
            start = Offset(plot.left, y),
            end = Offset(plot.right, y),
            strokeWidth = style.hairline.toPx(),
        )
        val text = measurer.measure(labels[index], style.label)
        drawText(text, topLeft = Offset(plot.right + style.gap.toPx(), y - text.size.height / 2f))
    }
}

private fun DrawScope.drawDates(
    model: WeightChartModel,
    plot: Plot,
    measurer: TextMeasurer,
    labels: List<String>,
    style: ChartStyle,
) {
    model.xTicks.forEachIndexed { index, day ->
        val text = measurer.measure(labels[index], style.label)
        val x = (plot.x(day) - text.size.width / 2f).coerceIn(plot.left, size.width - text.size.width)
        drawText(text, topLeft = Offset(x, size.height - text.size.height))
    }
}

private fun DrawScope.drawGoal(
    model: WeightChartModel,
    plot: Plot,
    measurer: TextMeasurer,
    offChartText: String?,
    style: ChartStyle,
) {
    val goal = model.goal ?: return
    when (model.goalPlacement) {
        GoalPlacement.ON_CHART -> drawLine(
            color = style.goal,
            start = Offset(plot.left, plot.y(goal)),
            end = Offset(plot.right, plot.y(goal)),
            strokeWidth = style.hairline.toPx() * 2,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(style.dash.toPx(), style.dash.toPx())),
        )

        GoalPlacement.BELOW, GoalPlacement.ABOVE -> offChartText?.let {
            val text = measurer.measure(it, style.goalLabel)
            val y = if (model.goalPlacement == GoalPlacement.BELOW) plot.bottom - text.size.height else plot.top
            drawText(text, topLeft = Offset(plot.left, y))
        }

        GoalPlacement.NONE -> Unit
    }
}

/** The 7-day average as a monotone cubic curve (it never overshoots), with a soft wash below. */
private fun DrawScope.drawTrend(model: WeightChartModel, plot: Plot, style: ChartStyle) {
    if (model.points.size < 2) return
    val offsets = model.points.map { plot.at(it.date, it.trend) }
    val line = monotonePath(offsets)
    val wash = Path().apply {
        addPath(line)
        lineTo(offsets.last().x, plot.bottom)
        lineTo(offsets.first().x, plot.bottom)
        close()
    }
    drawPath(
        wash,
        Brush.verticalGradient(
            listOf(style.line.copy(alpha = WASH_ALPHA), style.line.copy(alpha = 0f)),
            startY = plot.top,
            endY = plot.bottom,
        ),
    )
    drawPath(line, style.line, style = Stroke(width = style.trendWidth.toPx(), cap = StrokeCap.Round))
}

/** Fritsch–Carlson monotone cubic through [points], sorted by x. */
internal fun monotonePath(points: List<Offset>): Path {
    val path = Path()
    points.firstOrNull()?.let { path.moveTo(it.x, it.y) }
    if (points.size < 2) return path
    val n = points.size
    val slopes = (0 until n - 1).map { i ->
        val dx = points[i + 1].x - points[i].x
        if (dx == 0f) 0f else (points[i + 1].y - points[i].y) / dx
    }
    val tangents = FloatArray(n) { i ->
        when (i) {
            0 -> slopes[0]
            n - 1 -> slopes[n - 2]
            else -> if (slopes[i - 1] * slopes[i] <= 0f) 0f else (slopes[i - 1] + slopes[i]) / 2f
        }
    }
    for (i in 0 until n - 1) {
        if (slopes[i] == 0f) {
            tangents[i] = 0f
            tangents[i + 1] = 0f
        } else {
            val a = tangents[i] / slopes[i]
            val b = tangents[i + 1] / slopes[i]
            val h = a * a + b * b
            if (h > MONOTONE_LIMIT) {
                val t = THREE / kotlin.math.sqrt(h)
                tangents[i] = t * a * slopes[i]
                tangents[i + 1] = t * b * slopes[i]
            }
        }
    }
    for (i in 0 until n - 1) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val third = (p1.x - p0.x) / THREE
        path.cubicTo(
            p0.x + third, p0.y + tangents[i] * third,
            p1.x - third, p1.y - tangents[i + 1] * third,
            p1.x, p1.y,
        )
    }
    return path
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(model: WeightChartModel, unit: WeightUnit) {
    val colors = PeakTheme.extendedColors.data
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
    ) {
        LegendItem(
            text = stringResource(R.string.progress_legend_weigh_ins),
            color = colors.weight.color.copy(alpha = POINT_ALPHA),
            mark = LegendMark.Dot,
        )
        LegendItem(stringResource(R.string.progress_weight_average), colors.weight.color, LegendMark.Line)
        model.goal?.let {
            LegendItem(
                text = stringResource(R.string.progress_legend_goal, shownWeightText(it, unit)),
                color = colors.goal.color,
                mark = LegendMark.Dash,
                modifier = Modifier.testTag("progress-weight-goal"),
            )
        }
    }
}

private enum class LegendMark { Dot, Line, Dash }

@Composable
private fun LegendItem(text: String, color: Color, mark: LegendMark, modifier: Modifier = Modifier) {
    val stroke = dimensionResource(R.dimen.progress_chart_trend_width)
    val dash = dimensionResource(R.dimen.home_chart_dash)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
        modifier = modifier.height(IntrinsicSize.Min),
    ) {
        // The mark is as tall as the label's line and twice as wide: no fixed size.
        Canvas(
            Modifier
                .fillMaxHeight()
                .aspectRatio(LEGEND_MARK_RATIO, matchHeightConstraintsFirst = true),
        ) {
            val y = size.height / 2
            when (mark) {
                LegendMark.Dot -> drawCircle(color, radius = stroke.toPx(), center = Offset(size.width / 2, y))
                LegendMark.Line -> drawLine(color, Offset(0f, y), Offset(size.width, y), stroke.toPx(), StrokeCap.Round)
                LegendMark.Dash -> drawLine(
                    color,
                    Offset(0f, y),
                    Offset(size.width, y),
                    stroke.toPx() * 2 / THREE,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), dash.toPx() / 2)),
                )
            }
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Date skeletons for the axis, written in Peak's language by [localizedDateFormat]. */
private val DateLabelStyle.skeleton: String
    get() = when (this) {
        DateLabelStyle.DAY -> "MMMd"
        DateLabelStyle.MONTH -> "MMM"
        DateLabelStyle.MONTH_YEAR -> "MMMy"
    }

@Composable
private fun selectionText(point: ChartPoint, unit: WeightUnit, today: LocalDate): String {
    val day = if (point.date == today) {
        stringResource(R.string.progress_today_title)
    } else {
        localizedDate(point.date, if (point.date.year == today.year) "EEEMMMd" else "yEEEMMMd")
    }
    return stringResource(
        R.string.progress_chart_selection,
        day,
        shownWeightText(point.value, unit),
        shownWeightText(point.trend, unit),
    )
}

@Composable
private fun rangeText(model: WeightChartModel): String {
    val sameYear = model.start.year == model.end.year
    val from = localizedDate(model.start, if (sameYear) "MMMd" else "yMMMd")
    val to = localizedDate(model.end, "yMMMd")
    return stringResource(R.string.progress_range_dates, from, to)
}

@Composable
private fun emptyText(model: WeightChartModel): String = stringResource(
    when {
        model.isCustom -> R.string.progress_chart_empty_custom
        model.range == ChartRange.MONTH -> R.string.progress_chart_empty_month
        model.range == ChartRange.QUARTER -> R.string.progress_chart_empty_quarter
        else -> R.string.progress_chart_empty_year
    },
)

@Composable
internal fun rangeName(range: ChartRange): String = stringResource(
    when (range) {
        ChartRange.MONTH -> R.string.progress_range_month_name
        ChartRange.QUARTER -> R.string.progress_range_quarter_name
        ChartRange.YEAR -> R.string.progress_range_year_name
        ChartRange.ALL -> R.string.progress_range_all_name
    },
)

/** What TalkBack reads for the chart: first and last weigh-in, lowest, highest and the goal. */
@Composable
private fun summaryText(model: WeightChartModel, unit: WeightUnit): String {
    val format = localizedDateFormat("MMMd")
    val first = model.points.first()
    val last = model.points.last()
    // A range picked in the calendar is read as its dates.
    val range = if (model.isCustom) rangeText(model) else rangeName(model.range)
    if (model.isThin) {
        return stringResource(
            R.string.progress_chart_summary_one,
            range,
            shownWeightText(first.value, unit),
            first.date.format(format),
        )
    }
    val args = arrayOf(
        range,
        shownWeightText(first.value, unit),
        first.date.format(format),
        shownWeightText(last.value, unit),
        last.date.format(format),
        shownWeightText(model.lowest!!.value, unit),
        shownWeightText(model.highest!!.value, unit),
    )
    return model.goal?.let { stringResource(R.string.progress_chart_summary_goal, *args, shownWeightText(it, unit)) }
        ?: stringResource(R.string.progress_chart_summary, *args)
}

private const val CHART_ASPECT_RATIO = 1.6f
private const val LEGEND_MARK_RATIO = 2f
private const val POINT_ALPHA = 0.4f
private const val GRID_ALPHA = 0.6f
private const val GUIDE_ALPHA = 0.5f
private const val WASH_ALPHA = 0.18f
private const val MONOTONE_LIMIT = 9f
private const val THREE = 3f

//region Previews
internal val previewToday: LocalDate = LocalDate.of(2026, 12, 19)

/** Three months of weigh-ins most mornings, falling from 97.6 to about 94 with daily noise. */
internal val previewDaily: Map<LocalDate, Double> = (0L..92L)
    .filter { it % 7 != 3L && it % 11 != 5L }
    .associate { daysAgo ->
        val noise = listOf(0.4, -0.3, 0.1, 0.6, -0.5, 0.2, -0.1)[(daysAgo % 7).toInt()]
        previewToday.minusDays(daysAgo) to 94.0 + daysAgo * 0.039 + noise
    }
    .toSortedMap()

@Composable
private fun ChartPreview(model: WeightChartModel, selected: LocalDate? = null) = PeakPreview {
    WeightChart(model, WeightUnit.KG, previewToday, selected, onSelect = {}, Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightChartQuarterPreview() = ChartPreview(
    WeightChartModel.build(previewDaily, previewToday, ChartRange.QUARTER, WeightUnit.KG, goalKg = 92.0),
)

@PreviewLightDark
@Composable
private fun WeightChartMonthSelectedPreview() = ChartPreview(
    WeightChartModel.build(previewDaily, previewToday, ChartRange.MONTH, WeightUnit.KG, goalKg = 92.0),
    selected = previewToday.minusDays(8),
)

@PreviewLightDark
@Composable
private fun WeightChartFarGoalPreview() = ChartPreview(
    WeightChartModel.build(previewDaily, previewToday, ChartRange.MONTH, WeightUnit.KG, goalKg = 80.0),
)

@PreviewLightDark
@Composable
private fun WeightChartOnePreview() = ChartPreview(
    WeightChartModel.build(
        mapOf(previewToday to 94.1),
        previewToday,
        ChartRange.QUARTER,
        WeightUnit.KG,
        goalKg = null,
    ),
)

@PreviewLightDark
@Composable
private fun WeightChartEmptyRangePreview() = ChartPreview(
    WeightChartModel.build(
        mapOf(LocalDate.of(2026, 8, 1) to 98.0, LocalDate.of(2026, 8, 20) to 97.2),
        previewToday,
        ChartRange.MONTH,
        WeightUnit.KG,
        goalKg = 90.0,
    ),
)
@PreviewLightDark
@Composable
private fun WeightChartCustomRangePreview() = ChartPreview(
    WeightChartModel.build(
        previewDaily,
        previewToday,
        ChartRange.QUARTER,
        WeightUnit.KG,
        goalKg = 92.0,
        customStart = previewToday.minusDays(20),
    ),
)
//endregion
