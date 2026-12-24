package dev.tomislavmiksik.peak.core.domain.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin

/** The Health Connect numbers on Home that open a detail screen (TOM-155). */
enum class HealthMetric { Steps, Sleep, HeartRate, Energy }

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

//region Sleep
enum class SleepStage { Deep, Light, Rem, Awake }

/**
 * One sleep, a night or a nap, joined from the sessions it was recorded in (see
 * [SleepRule][dev.tomislavmiksik.peak.core.domain.SleepRule]). It belongs to the day it ended on.
 */
data class Sleep(
    val start: ZonedDateTime,
    val end: ZonedDateTime,
    /** Time awake in between, as far as it was recorded. */
    val awake: Duration = Duration.ZERO,
    /** Empty when the app that recorded it doesn't tell stages apart. */
    val stages: Map<SleepStage, Duration> = emptyMap(),
    /** The app that recorded it. */
    val source: String = "",
) {
    /** From [start] to [end], time awake included. */
    val length: Duration get() = Duration.between(start, end)

    val asleep: Duration get() = (length - awake).coerceAtLeast(Duration.ZERO)

    /** The time asleep, which is the number Peak shows, also on Home. */
    val minutes: Long get() = asleep.toMinutes()
}

/** A day's main sleep, [night], also when it was in the daytime; null when the day has only [naps]. */
data class SleepDayReport(val night: Sleep?, val naps: List<Sleep> = emptyList()) : DetailReport {
    override val isEmpty: Boolean get() = night == null && naps.isEmpty()
}

/** The days of a week or month with sleep. Naps count in none of the numbers. */
data class SleepRangeReport(val range: DayRange, val days: Map<LocalDate, SleepDayReport>) : DetailReport {
    override val isEmpty: Boolean get() = days.isEmpty()
    val nights: List<Sleep> get() = days.values.mapNotNull { it.night }
    val averageMinutes: Long
        get() = if (nights.isEmpty()) 0 else nights.map { it.minutes }.average().roundToLong()
    val averageBedtime: LocalTime? get() = averageTime(nights.map { it.start.toLocalTime() })
    val averageWake: LocalTime? get() = averageTime(nights.map { it.end.toLocalTime() })
    val longNights: Int get() = nights.count { it.isLong }
}

/** At least 7 hours asleep. */
val Sleep.isLong: Boolean get() = asleep >= LONG_SLEEP

val LONG_SLEEP: Duration = Duration.ofHours(7)

/**
 * The average on the clock's face, so 23:30 and 00:30 average to midnight, not noon. Null for no times, or
 * when they are spread so evenly around the clock that there is no average.
 */
fun averageTime(times: List<LocalTime>): LocalTime? {
    val angles = times.map { it.toSecondOfDay() * 2 * PI / SECONDS_PER_DAY }
    val x = angles.sumOf { cos(it) }
    val y = angles.sumOf { sin(it) }
    if (times.isEmpty() || x * x + y * y < NO_DIRECTION) return null
    val minutes = (atan2(y, x) * MINUTES_PER_DAY / (2 * PI)).roundToInt()
    return LocalTime.MIDNIGHT.plusMinutes(minutes.toLong())
}

private const val SECONDS_PER_DAY = 24 * 60 * 60
private const val MINUTES_PER_DAY = 24 * 60
private const val NO_DIRECTION = 1e-9
//endregion

//region Heart rate
data class HeartRates(val average: Long, val lowest: Long, val highest: Long)

data class HeartReading(val time: LocalTime, val bpm: Long)

/** The lowest and highest of one hour starting at [start]; [rates] is null without readings. */
data class HeartHour(val start: LocalTime, val rates: HeartRates?)

data class HeartDayReport(
    val rates: HeartRates?,
    val latest: HeartReading?,
    val hours: List<HeartHour>,
) : DetailReport {
    override val isEmpty: Boolean get() = rates == null
}

data class HeartRangeReport(val range: DayRange, val days: Map<LocalDate, HeartRates>) : DetailReport {
    override val isEmpty: Boolean get() = days.isEmpty()

    /** The average of the days' averages, so a day with a workout's many readings weighs the same. */
    val average: Long
        get() = if (days.isEmpty()) 0 else days.values.map { it.average }.average().roundToLong()
    val lowest: Long get() = days.values.minOfOrNull { it.lowest } ?: 0
    val highest: Long get() = days.values.maxOfOrNull { it.highest } ?: 0
}
//endregion

//region Energy
/** Calories burned. [active] is null without permission or data. */
data class EnergyTotal(val total: Double, val active: Double?) {
    /** Null when the two don't fit together, as when they come from different apps. */
    val atRest: Double? get() = active?.let { total - it }?.takeIf { it >= 0 }
}

/**
 * [isEstimate]: no app recorded energy, and [total] is what Health Connect reckons a body burns at rest. Only
 * today has it, because Home shows it too.
 */
data class EnergyDayReport(val total: EnergyTotal?, val isEstimate: Boolean = false) : DetailReport {
    override val isEmpty: Boolean get() = total == null
}

data class EnergyRangeReport(val range: DayRange, val days: Map<LocalDate, EnergyTotal>) : DetailReport {
    override val isEmpty: Boolean get() = days.isEmpty()
    val total: Double get() = days.values.sumOf { it.total }
    val average: Double get() = if (days.isEmpty()) 0.0 else total / days.size
    val highest: Double get() = days.values.maxOfOrNull { it.total } ?: 0.0

    /** Over the days that have it. */
    val averageActive: Double? get() = days.values.mapNotNull { it.active }.takeIf { it.isNotEmpty() }?.average()
}
//endregion
