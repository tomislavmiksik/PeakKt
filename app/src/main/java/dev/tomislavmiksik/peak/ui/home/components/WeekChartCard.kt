package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.home.model.DaySteps
import dev.tomislavmiksik.peak.ui.home.model.WeekSteps
import dev.tomislavmiksik.peak.ui.home.model.buildWeekSteps
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate
import java.time.format.TextStyle

/** This week's steps, Monday to Sunday, against the step goal. Opens Activity. */
@Composable
fun WeekChartCard(
    week: WeekSteps,
    goal: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PeakCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_week_title), style = MaterialTheme.typography.titleMedium)
            week.changeVsLastWeekPercent?.let { change ->
                Text(
                    text = stringResource(
                        R.string.home_week_change,
                        (if (change >= 0) "+" else "−") + "${kotlin.math.abs(change)}%",
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (change >= 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
        WeekBars(week.days, goal)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.home_week_total, week.total.formatCount()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.home_week_average, week.average.formatCount()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WeekBars(days: List<DaySteps>, goal: Long) {
    // Bars and the goal line share one plotting area, with the day labels below it, so a day
    // that hits the goal meets the line exactly at any font size.
    // The goal label's room above the bars: two of its lines, so it grows with the text size.
    val goalSpace = with(LocalDensity.current) { MaterialTheme.typography.labelSmall.lineHeight.toDp() } * 2
    val minBar = PeakSpacing.xs
    // The goal line sits at the top of the bar area unless a day went past it.
    val scaleMax = maxOf(goal, days.maxOfOrNull { it.steps } ?: 0L).coerceAtLeast(1L)
    val outline = MaterialTheme.colorScheme.outline
    // Under the goal the activity tint's soft fill, at the goal its colour (TOM-146).
    val activity = PeakTheme.extendedColors.data.activity
    val dash = dimensionResource(R.dimen.home_chart_dash)
    val lineWidth = dimensionResource(R.dimen.border_width_sm)
    val goalLabelGap = PeakSpacing.xxs

    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
        // The plot keeps its proportions: 110 dp tall on a 411 dp phone.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PLOT_ASPECT_RATIO),
        ) {
            val plotHeight = maxHeight
            val barArea = (plotHeight - goalSpace).coerceAtLeast(minBar)
            val goalY = goalSpace + barArea * (1f - goal.toFloat() / scaleMax)
            Canvas(Modifier.fillMaxSize()) {
                drawLine(
                    color = outline,
                    start = Offset(0f, goalY.toPx()),
                    end = Offset(size.width, goalY.toPx()),
                    strokeWidth = lineWidth.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), dash.toPx())),
                )
            }
            // Placed by its measured height, so it sits just above the line at any text size.
            Text(
                text = stringResource(R.string.home_week_goal, goal.formatCount()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .layout { measurable, constraints ->
                        val label = measurable.measure(constraints)
                        val top = (goalY - goalLabelGap).roundToPx() - label.height
                        layout(label.width, label.height) { label.place(0, top.coerceAtLeast(0)) }
                    },
            )
            Row(modifier = Modifier.fillMaxSize()) {
                days.forEach { day ->
                    val dayName = day.date.dayOfWeek
                        .getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0])
                    val dayDescription = when {
                        day.isFuture -> stringResource(R.string.home_week_day_future, dayName)
                        day.isToday -> stringResource(R.string.home_week_day_today, dayName, day.steps.formatCount())
                        else -> stringResource(R.string.home_week_day_steps, dayName, day.steps.formatCount())
                    }
                    // The bar's share of the plot's height; the minimum shows empty days.
                    val barShare = if (day.isFuture || day.steps == 0L) {
                        0f
                    } else {
                        barArea / plotHeight * (day.steps.toFloat() / scaleMax)
                    }
                    Box(
                        // The bar's height and colour carry the data, so TalkBack reads it as text.
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clearAndSetSemantics { contentDescription = dayDescription },
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(BAR_WIDTH_FRACTION)
                                .heightIn(min = minBar)
                                .fillMaxHeight(barShare)
                                .background(
                                    color = when (day.barTone(goal)) {
                                        WeekBarTone.Neutral -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        WeekBarTone.Soft -> activity.soft
                                        WeekBarTone.Full -> activity.color
                                    },
                                    shape = MaterialTheme.shapes.small,
                                ),
                        )
                    }
                }
            }
        }
        // Each bar already says its day, so the letters are left out for TalkBack.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics {},
        ) {
            days.forEach { day ->
                Text(
                    text = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, LocalConfiguration.current.locales[0]),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (day.isToday) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// 347 × 110 dp on a 411 dp phone; bars 28 dp of a 49.6 dp day column.
private const val PLOT_ASPECT_RATIO = 347f / 110f
private const val BAR_WIDTH_FRACTION = 28f / (347f / 7f)

//region Previews
@Preview(widthDp = 390)
@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeekChartCard_preview() {
    val today = LocalDate.of(2026, 12, 1)
    val steps = mapOf(
        today.minusDays(1) to 11_200L,
        today to 6_880L,
    ) + (1L..7L).associate { today.minusDays(1 + it) to 8_400L }
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            WeekChartCard(
                week = buildWeekSteps(steps, today),
                goal = 10_000,
                onClick = {},
                modifier = Modifier.padding(PeakSpacing.lg),
            )
        }
    }
}

/** Every kind of bar: reached the goal, under it, no steps, and days still to come. */
@Preview(widthDp = 390)
@PreviewLightDark
@Composable
private fun WeekChartCard_mixed_preview() {
    val today = LocalDate.of(2026, 12, 17) // Thursday
    val steps = mapOf(
        today.minusDays(3) to 12_400L,
        today.minusDays(2) to 6_100L,
        today to 4_200L,
    )
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            WeekChartCard(
                week = buildWeekSteps(steps, today),
                goal = 10_000,
                onClick = {},
                modifier = Modifier.padding(PeakSpacing.lg),
            )
        }
    }
}
//endregion
