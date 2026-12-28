package dev.tomislavmiksik.peak.core.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * How much a screen with a date bar shows at once (TOM-165): a day, a week from Monday to Sunday or a calendar
 * month; a time counted back from its last day; everything up to a day; or two days picked by hand.
 */
enum class Period { Day, Week, Month, LastMonth, LastQuarter, LastHalf, LastYear, All, Custom }

data class DayRange(val start: LocalDate, val end: LocalDate) {
    val days: List<LocalDate>
        get() = generateSequence(start) { it.plusDays(1) }.takeWhile { it <= end }.toList()

    operator fun contains(day: LocalDate): Boolean = day in start..end
}

/** The [period] a date bar shows: around [day] for a week or a calendar month, up to [day] for the rest. */
data class PeriodSelection(
    val period: Period,
    val day: LocalDate,
    /** Where [Period.Custom] starts. */
    val customStart: LocalDate? = null,
) {
    /** Its days. [Period.All] starts on [firstDay], the first one with anything to show. */
    fun range(firstDay: LocalDate? = null): DayRange = when (period) {
        Period.Day -> DayRange(day, day)
        Period.Week ->
            day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).let { DayRange(it, it.plusDays(SUNDAY)) }
        Period.Month -> DayRange(day.withDayOfMonth(1), day.with(TemporalAdjusters.lastDayOfMonth()))
        Period.All -> DayRange((firstDay ?: day).coerceAtMost(day), day)
        Period.Custom -> DayRange((customStart ?: day).coerceAtMost(day), day)
        else -> DayRange(shift(day, -1), day)
    }

    /** The whole period before this one; null for [Period.All]. */
    fun earlier(): PeriodSelection? = if (period == Period.All) null else moved(shift(day, -1))

    /** The whole period after this one, but no later than [today]; null when it already reaches today. */
    fun later(today: LocalDate): PeriodSelection? =
        if (period == Period.All || range().end >= today) null else moved(shift(day, 1).coerceAtMost(today))

    /**
     * On [today] again when it was on [before], the day that was today; otherwise as it is. Days picked by hand
     * stay as they were picked (TOM-177).
     */
    fun followingToday(before: LocalDate, today: LocalDate): PeriodSelection = when {
        period == Period.Custom -> this
        day >= before -> copy(day = today)
        else -> upTo(today)
    }

    /** [period] up to the same last day, or up to [today] after days picked by hand. */
    fun changedTo(period: Period, today: LocalDate): PeriodSelection =
        PeriodSelection(period, if (this.period == Period.Custom) today else day)

    /** Ending [today] at the latest. */
    fun upTo(today: LocalDate): PeriodSelection = if (day > today) copy(day = today) else this

    private fun moved(to: LocalDate) = copy(day = to, customStart = customStart?.plusDays(daysBetween(day, to)))

    private fun shift(from: LocalDate, count: Long): LocalDate = when (period) {
        Period.Day, Period.All -> from.plusDays(count)
        Period.Week -> from.plusWeeks(count)
        Period.Month, Period.LastMonth -> from.plusMonths(count)
        Period.LastQuarter -> from.plusMonths(count * QUARTER)
        Period.LastHalf -> from.plusMonths(count * HALF_YEAR)
        Period.LastYear -> from.plusYears(count)
        Period.Custom -> from.plusDays(count * (daysBetween(range().start, day) + 1))
    }

    private fun daysBetween(from: LocalDate, to: LocalDate) = to.toEpochDay() - from.toEpochDay()

    private companion object {
        const val SUNDAY = 6L
        const val QUARTER = 3L
        const val HALF_YEAR = 6L
    }
}
