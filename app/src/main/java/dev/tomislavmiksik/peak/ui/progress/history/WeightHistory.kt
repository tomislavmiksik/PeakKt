package dev.tomislavmiksik.peak.ui.progress.history

import androidx.compose.runtime.Immutable
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.units.UnitConverter
import dev.tomislavmiksik.peak.ui.progress.ChartPoint
import dev.tomislavmiksik.peak.ui.progress.WeightChartModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.ceil

/** One week of weigh-ins, Monday to Sunday, in the unit shown. */
@Immutable
data class WeightWeek(
    val monday: LocalDate,
    /** ISO week number and the year it belongs to. */
    val number: Int,
    val year: Int,
    val average: Double,
    /** Average minus the week before it in the list; null for the oldest. */
    val change: Double?,
    /** Each day's weigh-in, newest first. */
    val days: List<Pair<LocalDate, Double>>,
) {
    val lowest: Double get() = days.minOf { it.second }
    val highest: Double get() = days.maxOf { it.second }
}

/** Everything Weight history shows for a period, in the unit shown (TOM-113). */
@Immutable
data class WeightHistory(
    /** The 7-day average on the latest day with a weigh-in. */
    val average: Double,
    val chart: WeightChartModel,
    /** Change per week as a percentage of the weight the period started from. */
    val pacePercent: Double?,
    /** Distance to the goal weight; null without one. */
    val toGoal: Double?,
    /** The day the goal is reached at this pace; null when it can't be said. */
    val goalDate: LocalDate?,
    /** Newest first. */
    val weeks: List<WeightWeek>,
) {
    /** Where [WeightChartModel.change] is counted from. */
    val since: LocalDate? get() = chart.points.firstOrNull()?.date

    companion object {
        private const val PERCENT = 100
        private const val DAYS_IN_WEEK = 7
        private const val MAX_WEEKS = 104.0

        /** [all] is each day's weigh-in in kg, oldest first; null without any up to the period's last day. */
        fun build(
            all: Map<LocalDate, Double>,
            selection: PeriodSelection,
            unit: WeightUnit,
            goalKg: Double?,
        ): WeightHistory? {
            val daily = all.filterKeys { it <= selection.day }
            val latest = daily.keys.maxOrNull() ?: return null
            val chart = WeightChartModel.build(daily, selection, unit, goalKg)
            val averageKg = WeightTrend.weekAverage(daily, latest) ?: daily.getValue(latest)
            val average = UnitConverter.weightFromKg(averageKg, unit)
            val start: ChartPoint? = chart.points.firstOrNull()
            return WeightHistory(
                average = average,
                chart = chart,
                pacePercent = chart.perWeek?.let { it / requireNotNull(start).trend * PERCENT },
                toGoal = chart.goal?.let { abs(average - it) },
                goalDate = goalDate(average, chart.goal, chart.perWeek, chart.end),
                weeks = weeks(daily, chart.start, unit),
            )
        }

        private fun goalDate(average: Double, goal: Double?, perWeek: Double?, from: LocalDate): LocalDate? {
            if (goal == null || perWeek == null || perWeek == 0.0) return null
            val weeks = (goal - average) / perWeek
            return if (weeks > 0 && weeks <= MAX_WEEKS) {
                from.plusDays(ceil(weeks * DAYS_IN_WEEK).toLong())
            } else {
                null
            }
        }

        /** Whole weeks: the one [from] falls in starts on its Monday, before [from]. */
        private fun weeks(daily: Map<LocalDate, Double>, from: LocalDate, unit: WeightUnit): List<WeightWeek> {
            val byWeek = daily.entries
                .groupBy { it.key.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
                .toSortedMap()
            var before: Double? = null
            return byWeek.map { (monday, days) ->
                val shown = days.map { it.key to UnitConverter.weightFromKg(it.value, unit) }
                val average = shown.map { it.second }.average()
                WeightWeek(
                    monday = monday,
                    number = monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
                    year = monday.get(IsoFields.WEEK_BASED_YEAR),
                    average = average,
                    change = before?.let { average - it },
                    days = shown.sortedByDescending { it.first },
                ).also { before = average }
            }.filter { it.monday.plusDays(DAYS_IN_WEEK - 1L) >= from }.reversed()
        }
    }
}
