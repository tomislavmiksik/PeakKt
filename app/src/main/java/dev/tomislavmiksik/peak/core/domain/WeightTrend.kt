package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.SortedMap
import kotlin.math.abs

/**
 * Weekly numbers from measurements kept in Peak and copied from Health Connect (TOM-104).
 * A day counts once: its latest measurement, from any app; on the same time Health Connect's
 * copy wins over Peak's own entry (Decision 4).
 */
object WeightTrend {

    private val latestFirst = compareBy<Measurement>({ it.timestamp }, { it.sourceApp != null })

    /** The measurement that counts among [measurements] of [type]: the latest, Health Connect on a tie. */
    fun latest(measurements: List<Measurement>, type: MeasurementType): Measurement? =
        measurements.filter { it.type == type }.maxWithOrNull(latestFirst)

    /** Each day's value of [type], oldest day first. */
    fun dailyValues(measurements: List<Measurement>, type: MeasurementType): SortedMap<LocalDate, Double> =
        measurements.filter { it.type == type }
            .groupBy { it.date }
            .mapValues { (_, day) -> day.maxWith(latestFirst).value.toDouble() }
            .toSortedMap()

    /** The day with a value nearest to [day], at most [reach] days before or after; the earlier of two as near. */
    fun nearest(daily: SortedMap<LocalDate, Double>, day: LocalDate, reach: Long): Map.Entry<LocalDate, Double>? {
        fun Map.Entry<LocalDate, Double>.distance() = abs(ChronoUnit.DAYS.between(key, day))
        return daily.entries.minByOrNull { it.distance() }?.takeIf { it.distance() <= reach }
    }

    /** Mean of the days with a value in [from]..[to], or null when fewer than [minDays] have one. */
    fun average(daily: Map<LocalDate, Double>, from: LocalDate, to: LocalDate, minDays: Int = 1): Double? =
        daily.filterKeys { it in from..to }.values.takeIf { it.size >= maxOf(minDays, 1) }?.average()

    /** The 7 days ending on [end]; null when fewer than [minDays] of them have a value. */
    fun weekAverage(daily: Map<LocalDate, Double>, end: LocalDate, minDays: Int = 1): Double? =
        average(daily, end.minusDays(DAYS_IN_WEEK - 1), end, minDays)

    /** The 7 days ending on [end] against the 7 before, in percent; null without [minDays] in both. */
    fun weekChangePercent(daily: Map<LocalDate, Double>, end: LocalDate, minDays: Int = 1): Double? {
        val thisWeek = weekAverage(daily, end, minDays)
        val lastWeek = weekAverage(daily, end.minusDays(DAYS_IN_WEEK), minDays)
        return if (thisWeek == null || lastWeek == null) null else (thisWeek - lastWeek) / lastWeek * PERCENT
    }

    /** [weeks] weekly averages, oldest first, the last one ending on [end]; null for weeks without data. */
    fun weeklyAverages(daily: Map<LocalDate, Double>, end: LocalDate, weeks: Int = CHART_WEEKS): List<Double?> =
        (weeks - 1 downTo 0).map { weekAverage(daily, end.minusDays(it * DAYS_IN_WEEK)) }

    const val CHART_WEEKS = 8
    const val DAYS_IN_WEEK = 7L

    /** How far from a photo's day a weigh-in may be to stand in for that day's (TOM-174). */
    const val NEAREST_WEIGHT_DAYS = 7L
    private const val PERCENT = 100.0
}
