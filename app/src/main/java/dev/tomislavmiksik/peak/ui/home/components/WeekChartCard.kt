package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.home.model.DaySteps
import dev.tomislavmiksik.peak.ui.home.model.WeekSteps
import dev.tomislavmiksik.peak.ui.home.model.buildWeekSteps
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** This week's steps, Monday to Sunday, against the step goal. Opens Activity. */
@Composable
fun WeekChartCard(
    week: WeekSteps,
    goal: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_week_title), style = cardTitleStyle)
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
    val plotHeight = dimensionResource(R.dimen.home_chart_height) - dimensionResource(R.dimen.spacing_xl)
    val goalSpace = dimensionResource(R.dimen.home_chart_goal_label_space)
    val minBar = dimensionResource(R.dimen.chart_bar_min_height)
    val barArea = plotHeight - goalSpace
    // The goal line sits at the top of the bar area unless a day went past it.
    val scaleMax = maxOf(goal, days.maxOfOrNull { it.steps } ?: 0L).coerceAtLeast(1L)
    val goalY = goalSpace + barArea * (1f - goal.toFloat() / scaleMax)
    val outline = MaterialTheme.colorScheme.outline
    val dash = dimensionResource(R.dimen.home_chart_dash)
    val lineWidth = dimensionResource(R.dimen.border_width_sm)
    val goalLabelGap = dimensionResource(R.dimen.spacing_xxs)

    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_xs))) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(plotHeight),
        ) {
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
                    val dayName = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                    val dayDescription = when {
                        day.isFuture -> stringResource(R.string.home_week_day_future, dayName)
                        day.isToday -> stringResource(R.string.home_week_day_today, dayName, day.steps.formatCount())
                        else -> stringResource(R.string.home_week_day_steps, dayName, day.steps.formatCount())
                    }
                    val barHeight = if (day.isFuture || day.steps == 0L) {
                        minBar
                    } else {
                        maxOf(minBar, barArea * (day.steps.toFloat() / scaleMax))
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
                                .width(dimensionResource(R.dimen.home_chart_bar_width))
                                .height(barHeight)
                                .background(
                                    color = when {
                                        day.isFuture || day.steps == 0L ->
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        day.steps >= goal -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    },
                                    shape = RoundedCornerShape(dimensionResource(R.dimen.home_chip_radius)),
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
                    text = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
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

//region Previews
@Preview(widthDp = 390)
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
                modifier = Modifier.padding(dimensionResource(R.dimen.padding_screen)),
            )
        }
    }
}
//endregion
