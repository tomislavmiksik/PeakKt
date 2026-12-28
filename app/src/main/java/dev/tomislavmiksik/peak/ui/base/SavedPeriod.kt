package dev.tomislavmiksik.peak.ui.base

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import java.time.LocalDate

/** The day in a route's arguments or saved state, for [savedPeriod]. */
const val SAVED_DAY = "day"
private const val SAVED_PERIOD = "period"
private const val SAVED_START = "period-start"

/** What a date bar showed when Android closed the app in the background, or [default] on [today]. */
fun SavedStateHandle.savedPeriod(default: Period, today: LocalDate): PeriodSelection {
    val saved = PeriodSelection(
        period = get<String>(SAVED_PERIOD)?.let(Period::valueOf) ?: default,
        day = get<String>(SAVED_DAY)?.let(LocalDate::parse) ?: today,
        customStart = get<String>(SAVED_START)?.let(LocalDate::parse),
    )
    // Up to TOM-177 a range up to today was saved without its last day: it gets this one, and keeps it.
    if (saved.period == Period.Custom) savePeriod(saved, today)
    return saved
}

/**
 * Keeps [selection] for [savedPeriod]; one on [today] is saved without its day, so it opens on the new day. Days
 * picked by hand are always saved.
 */
fun SavedStateHandle.savePeriod(selection: PeriodSelection, today: LocalDate) {
    set(SAVED_PERIOD, selection.period.name)
    set(SAVED_DAY, selection.day.toString().takeIf { selection.period == Period.Custom || selection.day != today })
    set(SAVED_START, selection.customStart?.toString())
}

/** Nothing saved and no day asked for: the screen opens as it likes. */
val SavedStateHandle.hasNoPeriod: Boolean
    get() = get<String>(SAVED_PERIOD) == null && get<String>(SAVED_DAY) == null
