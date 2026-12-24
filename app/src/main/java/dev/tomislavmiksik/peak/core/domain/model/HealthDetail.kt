package dev.tomislavmiksik.peak.core.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** The Health Connect numbers on Home that open a detail screen (TOM-155). */
enum class HealthMetric { Steps }

/** What a detail screen shows at once. Weeks run Monday to Sunday, months are calendar months. */
enum class DetailPeriod {
    Day, Week, Month;

    /** The first and last day of the period [day] is in. */
    fun range(day: LocalDate): DayRange = when (this) {
        Day -> DayRange(day, day)
        Week -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).let { DayRange(it, it.plusDays(6)) }
        Month -> DayRange(day.withDayOfMonth(1), day.with(TemporalAdjusters.lastDayOfMonth()))
    }

    /** [day] moved by [count] periods: a month from January 31 ends up on February 28. */
    fun shift(day: LocalDate, count: Long): LocalDate = when (this) {
        Day -> day.plusDays(count)
        Week -> day.plusWeeks(count)
        Month -> day.plusMonths(count)
    }
}

data class DayRange(val start: LocalDate, val end: LocalDate) {
    val days: List<LocalDate>
        get() = generateSequence(start) { it.plusDays(1) }.takeWhile { it <= end }.toList()

    operator fun contains(day: LocalDate): Boolean = day in start..end
}

/** Whether Peak may read a metric right now. */
sealed interface DetailAccess {
    /** Health Connect isn't installed or needs an update. */
    data object NotInstalled : DetailAccess

    data object NoPermission : DetailAccess

    /** Without [history], Health Connect hides data from more than 30 days before it was connected. */
    data class Granted(val history: Boolean) : DetailAccess
}

/** What a detail screen shows for one period. A day or an hour without data is missing or null, never zero. */
sealed interface DetailReport {
    val isEmpty: Boolean
}

/** A day's steps. [distanceMeters] is null without data or permission. */
data class StepsTotal(val steps: Long, val distanceMeters: Double?)

/** One hour of a day, starting at [start]; null without data. A day has 23 or 25 when the clocks change. */
data class HourValue(val start: LocalTime, val value: Double?)

/** A day's [total], null without data, and its hours. */
data class StepsDayReport(val total: StepsTotal?, val hours: List<HourValue>) : DetailReport {
    override val isEmpty: Boolean get() = total == null

    /** The first of the hours with the most steps. */
    val busiestHour: LocalTime?
        get() = hours.filter { (it.value ?: 0.0) > 0 }.maxByOrNull { it.value ?: 0.0 }?.start
}

/** The days of a week or month that have steps. */
data class StepsRangeReport(val range: DayRange, val days: Map<LocalDate, StepsTotal>) : DetailReport {
    override val isEmpty: Boolean get() = days.isEmpty()
    val total: Long get() = days.values.sumOf { it.steps }

    /** Per day with data. */
    val average: Long get() = if (days.isEmpty()) 0 else Math.round(total.toDouble() / days.size)
    val best: Long get() = days.values.maxOfOrNull { it.steps } ?: 0

    fun goalDays(goal: Long): Int = days.values.count { it.steps >= goal }
}
