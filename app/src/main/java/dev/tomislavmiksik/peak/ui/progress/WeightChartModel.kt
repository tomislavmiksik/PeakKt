package dev.tomislavmiksik.peak.ui.progress

import androidx.compose.runtime.Immutable
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.units.UnitConverter
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.floor

/** The weight chart's ranges, counted back from today (TOM-104, change 0023). */
enum class ChartRange { MONTH, QUARTER, YEAR, ALL }

/** One weigh-in on the chart, in the unit shown: the day's weight and its 7-day average. */
@Immutable
data class ChartPoint(val date: LocalDate, val value: Double, val trend: Double)

/** Where the goal sits: on the chart, or off its bottom or top edge (drawn as a label there). */
enum class GoalPlacement { NONE, ON_CHART, BELOW, ABOVE }

/** Everything the weight chart draws, in the unit shown (kg or lb). */
@Immutable
data class WeightChartModel(
    val range: ChartRange,
    /** The range was picked in the calendar; no range chip is selected. */
    val isCustom: Boolean = false,
    val start: LocalDate,
    val end: LocalDate,
    /** Weigh-ins in the range, oldest first. Empty: "No weigh-ins in the last …". */
    val points: List<ChartPoint>,
    val yMin: Double,
    val yMax: Double,
    /** Round values for the weight axis, low to high, within [yMin]..[yMax]. */
    val yTicks: List<Double>,
    /** Days to label on the date axis. */
    val xTicks: List<LocalDate>,
    val xLabelStyle: DateLabelStyle,
    val goal: Double?,
    val goalPlacement: GoalPlacement,
    /** Trend at the last weigh-in minus trend at the first; null without two days 7+ days apart. */
    val change: Double?,
    /** [change] spread over the days between them, × 7. */
    val perWeek: Double?,
) {
    val isEmpty: Boolean get() = points.isEmpty()

    /** One weigh-in only: the chart asks for more. */
    val isThin: Boolean get() = points.size == 1

    val lowest: ChartPoint? get() = points.minByOrNull { it.value }
    val highest: ChartPoint? get() = points.maxByOrNull { it.value }

    /** Position of [date] from 0 (start) to 1 (end); 0.5 when the range is one day. */
    fun xFraction(date: LocalDate): Float {
        val span = ChronoUnit.DAYS.between(start, end)
        return if (span == 0L) HALF else ChronoUnit.DAYS.between(start, date).toFloat() / span
    }

    /** Position of [value] from 0 (bottom) to 1 (top). */
    fun yFraction(value: Double): Float = ((value - yMin) / (yMax - yMin)).toFloat()

    /** The weigh-in nearest to [fraction] across the chart. */
    fun nearest(fraction: Float): ChartPoint? = points.minByOrNull { kotlin.math.abs(xFraction(it.date) - fraction) }

    companion object {
        fun build(
            daily: Map<LocalDate, Double>,
            today: LocalDate,
            range: ChartRange,
            unit: WeightUnit,
            goalKg: Double?,
            /** A range picked in the calendar: it starts here and ends on [today]. */
            customStart: LocalDate? = null,
        ): WeightChartModel {
            val sorted = daily.toSortedMap()
            val start = customStart ?: when (range) {
                ChartRange.MONTH -> today.minusMonths(1)
                ChartRange.QUARTER -> today.minusMonths(QUARTER_MONTHS)
                ChartRange.YEAR -> today.minusYears(1)
                ChartRange.ALL -> sorted.keys.firstOrNull()?.coerceAtMost(today) ?: today
            }
            fun shown(kg: Double) = UnitConverter.weightFromKg(kg, unit)
            val points = sorted.filterKeys { it in start..today }.map { (day, kg) ->
                ChartPoint(day, shown(kg), shown(WeightTrend.weekAverage(sorted, day) ?: kg))
            }
            val goal = goalKg?.let(::shown)
            val values = points.flatMap { listOf(it.value, it.trend) }
            val (yTicks, goalPlacement) = yAxis(values, goal)
            val first = points.firstOrNull()
            val last = points.lastOrNull()
            val days = if (first != null && last != null) ChronoUnit.DAYS.between(first.date, last.date) else 0L
            val change = if (first != null && last != null && days >= DAYS_IN_WEEK) last.trend - first.trend else null
            val (xTicks, style) = xAxis(start, today)
            return WeightChartModel(
                range = range,
                isCustom = customStart != null,
                start = start,
                end = today,
                points = points,
                yMin = yTicks.first(),
                yMax = yTicks.last(),
                yTicks = yTicks,
                xTicks = xTicks,
                xLabelStyle = style,
                goal = goal,
                goalPlacement = goalPlacement,
                change = change,
                perWeek = change?.let { it / days * DAYS_IN_WEEK },
            )
        }

        /**
         * Round ticks around [values]. The goal joins them when it lies within the data's span
         * (at least one unit) below or above it; further away it would flatten the trend.
         */
        private fun yAxis(values: List<Double>, goal: Double?): Pair<List<Double>, GoalPlacement> {
            if (values.isEmpty()) {
                val centre = goal ?: 0.0
                return ticks(centre - 1, centre + 1) to if (goal == null) GoalPlacement.NONE else GoalPlacement.ON_CHART
            }
            val low = values.min()
            val high = values.max()
            val reach = (high - low).coerceAtLeast(1.0)
            val placement = when {
                goal == null -> GoalPlacement.NONE
                goal < low - reach -> GoalPlacement.BELOW
                goal > high + reach -> GoalPlacement.ABOVE
                else -> GoalPlacement.ON_CHART
            }
            val withGoal = if (placement == GoalPlacement.ON_CHART && goal != null) values + goal else values
            return ticks(withGoal.min(), withGoal.max()) to placement
        }

        /** Three to five round values covering [low]..[high]. */
        internal fun ticks(low: Double, high: Double): List<Double> {
            val middle = (low + high) / 2
            val (from, to) = if (high - low < MIN_SPAN) middle - MIN_SPAN / 2 to middle + MIN_SPAN / 2 else low to high
            // The smallest step whose rounded-out ends still give at most four gaps (five ticks).
            val step = NICE_STEPS.first { gaps(from, to, it) <= MAX_TICK_GAPS }
            val first = floor(from / step + EPSILON) * step
            return (0..gaps(from, to, step)).map { first + it * step }
        }

        private fun gaps(from: Double, to: Double, step: Double): Int =
            Math.round(ceil(to / step - EPSILON) - floor(from / step + EPSILON)).toInt()

        private fun xAxis(start: LocalDate, end: LocalDate): Pair<List<LocalDate>, DateLabelStyle> {
            val days = ChronoUnit.DAYS.between(start, end)
            return when {
                days == 0L -> listOf(end) to DateLabelStyle.DAY
                days <= WEEKLY_UP_TO -> {
                    val step = if (days <= DAYS_IN_WEEK * 2) 2L else DAYS_IN_WEEK
                    generateSequence(end) { it.minusDays(step) }.takeWhile { it >= start }.toList().reversed() to
                        DateLabelStyle.DAY
                }

                else -> {
                    val months = ChronoUnit.MONTHS.between(start.withDayOfMonth(1), end.withDayOfMonth(1))
                    val every = when {
                        months <= MONTHLY_UP_TO -> 1L
                        months <= QUARTERLY_UP_TO -> QUARTER_MONTHS
                        else -> ceil(months.toDouble() / MAX_TICK_GAPS).toLong().coerceAtLeast(1)
                    }
                    val firsts = generateSequence(start.withDayOfMonth(1).plusMonths(1)) { it.plusMonths(every) }
                        .takeWhile { it <= end }.toList()
                    // The year joins the months whenever the range reaches into another year.
                    firsts to if (start.year != end.year) DateLabelStyle.MONTH_YEAR else DateLabelStyle.MONTH
                }
            }
        }

        private const val HALF = 0.5f
        private const val QUARTER_MONTHS = 3L
        private const val DAYS_IN_WEEK = 7L
        private const val WEEKLY_UP_TO = 45L
        private const val MONTHLY_UP_TO = 6L
        private const val QUARTERLY_UP_TO = 14L
        private const val MAX_TICK_GAPS = 4
        private const val MIN_SPAN = 1.0
        private const val EPSILON = 1e-9
        private val NICE_STEPS = listOf(0.1, 0.2, 0.5, 1.0, 2.0, 5.0, 10.0, 20.0, 50.0, 100.0)
    }
}

/** How the date axis labels its days: "Dec 12", "Dec", or "Dec 2025". */
enum class DateLabelStyle { DAY, MONTH, MONTH_YEAR }
