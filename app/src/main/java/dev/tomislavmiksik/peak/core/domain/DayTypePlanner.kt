package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Works out a day's type from the week's plan (TOM-100).
 *
 * The plan is the weekdays scheduled as Training, or Monday, Wednesday, Friday and Sunday when
 * nothing is scheduled. A day is Training while the planned trainings from Monday through that
 * day outnumber the earlier days done as Training. So a missed training moves to the next day,
 * as the next one in line, and the count starts again every Monday. An earlier day with no
 * stored day type (the app wasn't opened) counts as missed, but only from [firstDay], the first
 * day the app was used: days before it are neither planned nor missed. A day with no training
 * owed is its scheduled custom day type (Refeed on Saturday), or Rest (TOM-105).
 */
object DayTypePlanner {

    /** The training days when no schedule is saved; My regimen shows them as the schedule. */
    val DEFAULT_TRAINING_DAYS =
        setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY)

    data class PlannedDay(
        val dayTypeId: String,
        /** The weekday whose training the day takes over, when it isn't the day's own. */
        val movedFrom: DayOfWeek?,
    )

    /**
     * @param schedule each scheduled weekday's day type id; empty when nothing is scheduled.
     * @param earlierDays the stored day type of this week's days before [date]; a missing date or
     *   a null value means the day had none.
     * @param firstDay the first date with a stored day type, or null when there is none yet.
     */
    fun plan(
        date: LocalDate,
        schedule: Map<DayOfWeek, String>,
        earlierDays: Map<LocalDate, String?>,
        firstDay: LocalDate? = null,
    ): PlannedDay {
        val training = BuiltInDayType.Training.id
        val plannedDays = if (schedule.isEmpty()) {
            DEFAULT_TRAINING_DAYS
        } else {
            schedule.filterValues { it == training }.keys
        }
        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        // A first use later this week (or today, with nothing stored yet) starts the count there.
        val start = maxOf(monday, minOf(firstDay ?: date, date))
        val plannedSoFar = DayOfWeek.entries
            .filter { it in plannedDays && it >= start.dayOfWeek && it <= date.dayOfWeek }
        val done = generateSequence(start) { it.plusDays(1) }
            .takeWhile { it < date }
            .count { earlierDays[it] == training }

        if (plannedSoFar.size <= done) {
            val scheduled = schedule[date.dayOfWeek]?.takeIf { it != training }
            return PlannedDay(scheduled ?: BuiltInDayType.Rest.id, movedFrom = null)
        }
        // Trainings are done in the order they were planned, so this day takes the first one not
        // done yet.
        val next = plannedSoFar[done]
        return PlannedDay(training, movedFrom = next.takeIf { it != date.dayOfWeek })
    }
}
