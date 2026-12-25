package dev.tomislavmiksik.peak.ui.healthdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.HourValue
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.StepsDayReport
import dev.tomislavmiksik.peak.core.domain.model.StepsRangeReport
import dev.tomislavmiksik.peak.core.domain.model.StepsTotal
import dev.tomislavmiksik.peak.core.units.UnitFormat
import dev.tomislavmiksik.peak.ui.base.clockTime
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.home.components.formatCount
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import kotlin.math.roundToInt

/** A day's steps: the total, its hours, the distance and how much of the goal it is. */
@Composable
internal fun StepsDayCard(report: StepsDayReport, goal: Long, unit: DistanceUnit, isToday: Boolean) {
    val total = report.total ?: return
    val busiest = report.busiestHour
    HomeCard {
        DetailHero(
            value = total.steps.formatCount(),
            unit = stringResource(R.string.detail_steps_unit),
            caption = if (isToday) stringResource(R.string.detail_today_so_far) else null,
        )
        DetailChart(
            columns = hourColumns(report.hours),
            family = PeakTheme.extendedColors.data.activity,
            description = if (busiest == null) {
                stringResource(R.string.detail_steps_chart_none)
            } else {
                stringResource(
                    R.string.detail_steps_chart_hours,
                    clockTime(busiest),
                    (report.hours.maxOf { it.value ?: 0.0 }).formatCount(),
                )
            },
        )
        DetailTiles(
            tiles = listOf(
                stringResource(R.string.detail_distance) to distanceText(total.distanceMeters, unit),
                stringResource(R.string.detail_of_goal) to if (goal > 0) {
                    stringResource(R.string.home_climb_percent, (total.steps * PERCENT / goal).roundToInt())
                } else {
                    stringResource(R.string.progress_no_value)
                },
                stringResource(R.string.detail_busiest_hour) to
                    (busiest?.let { clockTime(it) } ?: stringResource(R.string.progress_no_value)),
            ),
            tint = PeakTheme.extendedColors.data.activity,
        )
    }
}

/** A week's or month's steps a day over the days with data. */
@Composable
internal fun StepsRangeCard(report: StepsRangeReport, goal: Long, today: LocalDate) {
    val goalDays = report.goalDays(goal)
    HomeCard {
        DetailHero(
            value = report.average.formatCount(),
            unit = stringResource(R.string.detail_a_day),
            caption = averageCaption(report.days.keys, today),
        )
        DetailChart(
            columns = dayColumns(report.range) { day ->
                report.days[day]?.let { ChartColumn(it.steps.toDouble(), strong = it.steps >= goal) }
            },
            family = PeakTheme.extendedColors.data.activity,
            description = stringResource(
                R.string.detail_steps_chart_days,
                goalDays,
                report.days.size,
                goal.formatCount(),
            ),
            line = ChartLine(goal.toDouble(), stringResource(R.string.home_week_goal, goal.formatCount())),
        )
        DetailTiles(
            tiles = listOf(
                stringResource(R.string.detail_total) to report.total.formatCount(),
                stringResource(R.string.detail_best_day) to report.best.formatCount(),
                stringResource(R.string.detail_goal_days) to
                    stringResource(R.string.detail_of, goalDays, report.days.size),
            ),
            tint = PeakTheme.extendedColors.data.activity,
        )
    }
}

/** The rows under a week or month: each day's steps, distance and whether it reached the goal. */
@Composable
internal fun stepsRows(report: StepsRangeReport, goal: Long, unit: DistanceUnit, today: LocalDate): List<DayRow> =
    report.days.entries.sortedByDescending { it.key }.map { (day, total) ->
        val distance = total.distanceMeters?.let { distanceText(it, unit) }
        DayRow(
            day = day,
            value = total.steps.formatCount(),
            info = dayInfo(distance, isToday = day == today),
            goalReached = total.steps >= goal,
        )
    }

/** [text] with "so far" on today, which isn't over. */
@Composable
internal fun dayInfo(text: String?, isToday: Boolean): String? = when {
    !isToday -> text
    text == null -> stringResource(R.string.detail_so_far)
    else -> stringResource(R.string.detail_info_so_far, text)
}

@Composable
private fun distanceText(meters: Double?, unit: DistanceUnit): String =
    meters?.let { UnitFormat.distance(it, unit).asString() } ?: stringResource(R.string.progress_no_value)

/** A column per hour, with the time under every sixth. */
@Composable
internal fun hourColumns(hours: List<HourValue>): List<ChartColumn> = hours.mapIndexed { index, hour ->
    // By the clock, not the position: the day may have 23 or 25 hours.
    val isLabelled = hour.start.minute == 0 && hour.start.hour % LABEL_HOURS == 0 &&
        hours.getOrNull(index - 1)?.start != hour.start
    ChartColumn(hour.value, label = if (isLabelled) clockTime(hour.start) else null)
}

/** A column per day of [range]: weekday letters under a week, every seventh day's number under a month. */
@Composable
internal fun dayColumns(range: DayRange, column: @Composable (LocalDate) -> ChartColumn?): List<ChartColumn> {
    val days = range.days
    val locale = LocalConfiguration.current.locales[0]
    return days.map { day ->
        val label = when {
            days.size == DAYS_IN_WEEK -> day.dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, locale)
            (day.dayOfMonth - 1) % DAYS_IN_WEEK == 0 -> day.dayOfMonth.toString()
            else -> null
        }
        (column(day) ?: ChartColumn(null)).copy(label = label)
    }
}

private const val LABEL_HOURS = 6
private const val DAYS_IN_WEEK = 7
private const val PERCENT = 100.0

//region Previews
internal val previewDetailToday: LocalDate = LocalDate.of(2026, 12, 24)

internal val previewStepsDay = StepsDayReport(
    total = StepsTotal(6_840, 4_900.0),
    hours = List(24) { hour ->
        HourValue(LocalTime.of(hour, 0), (hour * 137 % 900).toDouble().takeIf { hour in 7..17 })
    },
)

internal fun previewStepsRange(period: Period): StepsRangeReport {
    val range = PeriodSelection(period, previewDetailToday).range()
    return StepsRangeReport(
        range = range,
        days = range.days.filter { it <= previewDetailToday && it.dayOfMonth != 22 }.associateWith {
            val steps = 5_000L + it.dayOfMonth * 2_713L % 8_000
            StepsTotal(steps, steps * 0.72)
        },
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun StepsDayCardPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg)) {
        StepsDayCard(previewStepsDay, goal = 10_000, DistanceUnit.KM, isToday = true)
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun StepsRangeCardPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        StepsRangeCard(previewStepsRange(Period.Week), goal = 10_000, previewDetailToday)
        StepsRangeCard(previewStepsRange(Period.Month), goal = 10_000, previewDetailToday)
    }
}
//endregion
