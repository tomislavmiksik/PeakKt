package dev.tomislavmiksik.peak.core.domain.energy

import dev.tomislavmiksik.peak.core.domain.WeightAdvisor
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * What maintenance can be measured from (TOM-157): the last [MaintenanceMeter.HISTORY_DAYS] days'
 * logged kcal and weigh-ins, one value a day. A day without an entry is missing from the map.
 */
data class MaintenanceHistory(
    val today: LocalDate,
    val kcalByDay: Map<LocalDate, Double>,
    val weightKgByDay: Map<LocalDate, Double>,
    /** The day Training's or Rest's targets last changed, or null while they are the first ones. */
    val targetsChangedOn: LocalDate? = null,
)

/** Maintenance measured over [days] days, and the [share] of it (0–1) that goes into the estimate. */
data class MeasuredMaintenance(val kcal: Double, val days: Int, val share: Double) {
    val isMostlyMeasured: Boolean get() = days * 2 >= MaintenanceMeter.MIN_DAYS + MaintenanceMeter.MAX_DAYS

    fun blendedWith(formulaKcal: Double): Double = share * kcal + (1 - share) * formulaKcal
}

/**
 * Measures maintenance from the food log and the weight trend: average logged kcal minus the energy
 * of the weight gained or lost. The reasons for each number are in change 0041's design.md.
 */
object MaintenanceMeter {

    const val MIN_DAYS = 14
    const val MAX_DAYS = 28

    /** A new target's first days, when water and glycogen move the weight. */
    const val SETTLING_DAYS = 7L

    /** Enough for [MAX_DAYS] before a change of targets whose own window isn't long enough yet. */
    const val HISTORY_DAYS = 56L

    private const val KCAL_PER_KG = 7700
    private const val MIN_LOGGED_SHARE = 0.8
    private const val MIN_SHARE = 0.2
    private const val MAX_SHARE = 0.8

    /** How far from the formula's maintenance the measured one may be. */
    private const val MAX_DIFFERENCE = 0.3

    // Under this a day is most likely half-logged, so it counts as not logged.
    private const val FULL_DAY_SHARE = 0.5
    private const val FULL_DAY_MAX_KCAL = 1000.0

    /** The measured maintenance, or null while [history] can't give one and [formulaKcal] stands alone. */
    fun measure(history: MaintenanceHistory, formulaKcal: Double): MeasuredMaintenance? {
        val fullDayKcal = minOf(formulaKcal * FULL_DAY_SHARE, FULL_DAY_MAX_KCAL)
        val fullDays = history.kcalByDay.filterValues { it >= fullDayKcal }
        val limits = formulaKcal * (1 - MAX_DIFFERENCE)..formulaKcal * (1 + MAX_DIFFERENCE)
        return bestWindow(history, fullDays)?.let { it.copy(kcal = it.kcal.coerceIn(limits)) }
    }

    /** The current target's days; until it has enough of them, the days before it. */
    private fun bestWindow(history: MaintenanceHistory, fullDays: Map<LocalDate, Double>): MeasuredMaintenance? {
        // The first targets have no date of change: they start with the food log (today without one).
        val firstLogged = history.kcalByDay.keys.minOrNull() ?: history.today
        val settled = firstLogged.plusDays(SETTLING_DAYS)
        // A date after today (the phone's clock was moved) is no change.
        val changedOn = history.targetsChangedOn?.takeIf { it <= history.today }
        val isNew = changedOn != null &&
            ChronoUnit.DAYS.between(changedOn, history.today) < SETTLING_DAYS + MIN_DAYS
        val (earliest, end) = when {
            changedOn == null -> settled to history.today.minusDays(1)
            isNew -> settled to changedOn.minusDays(1)
            else -> maxOf(settled, changedOn.plusDays(SETTLING_DAYS)) to history.today.minusDays(1)
        }
        return longestWindow(earliest, end, fullDays, history.weightKgByDay)
    }

    /** The longest window of [MIN_DAYS] to [MAX_DAYS] ending on [end] that has enough days, or null. */
    private fun longestWindow(
        earliest: LocalDate,
        end: LocalDate,
        fullDays: Map<LocalDate, Double>,
        weights: Map<LocalDate, Double>,
    ): MeasuredMaintenance? = (MAX_DAYS downTo MIN_DAYS).firstNotNullOfOrNull { days ->
        val start = end.minusDays(days - 1L)
        if (start < earliest) null else measure(start, end, days, fullDays, weights)
    }

    private fun measure(
        start: LocalDate,
        end: LocalDate,
        days: Int,
        fullDays: Map<LocalDate, Double>,
        weights: Map<LocalDate, Double>,
    ): MeasuredMaintenance? {
        val logged = fullDays.filterKeys { it in start..end }.values
        val lastWeek = WeightTrend.weekAverage(weights, end, WeightAdvisor.MIN_WEIGH_IN_DAYS)
        val firstWeek = WeightTrend.weekAverage(
            weights, start.plusDays(WeightTrend.DAYS_IN_WEEK - 1), WeightAdvisor.MIN_WEIGH_IN_DAYS,
        )
        if (logged.size < days * MIN_LOGGED_SHARE || lastWeek == null || firstWeek == null) return null
        // Each average stands for the middle of its week, so the two are a week less than the window apart.
        val kcalFromWeight = (lastWeek - firstWeek) * KCAL_PER_KG / (days - WeightTrend.DAYS_IN_WEEK)
        return MeasuredMaintenance(kcal = logged.average() - kcalFromWeight, days = days, share = share(days))
    }

    /** Mostly the formula at [MIN_DAYS], mostly measured at [MAX_DAYS], and evenly in between. */
    private fun share(days: Int): Double =
        MIN_SHARE + (MAX_SHARE - MIN_SHARE) * (days - MIN_DAYS) / (MAX_DAYS - MIN_DAYS)
}
