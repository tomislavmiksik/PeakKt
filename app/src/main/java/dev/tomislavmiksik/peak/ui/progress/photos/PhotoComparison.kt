package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.compose.runtime.Immutable
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.SortedMap

/** Two photos next to each other, and what changed from the older one's day to the newer one's. */
@Immutable
data class PhotoComparison(
    val left: StoredPhoto,
    val right: StoredPhoto,
    /** In kg: from the 7-day average on each day, or the nearest weigh-in where there is none (TOM-174). */
    val weight: PhotoChange,
    /** In cm: from the waist entry nearest to each day. */
    val waist: PhotoChange,
    val days: Long,
) {
    companion object {
        private const val WAIST_REACH_DAYS = 14L

        /**
         * [leftId] and [rightId] when they are among [photos], else the first and the latest. [photos]
         * are one angle's, on this phone, newest first; null with fewer than two.
         */
        fun of(
            photos: List<StoredPhoto>,
            measurements: List<Measurement>,
            leftId: Long? = null,
            rightId: Long? = null,
        ): PhotoComparison? {
            if (photos.size < 2) return null
            val left = photos.firstOrNull { it.id == leftId } ?: photos.last { it.id != rightId }
            val right = photos.firstOrNull { it.id == rightId && it != left } ?: photos.first { it != left }
            val older = minOf(left.date, right.date)
            val newer = maxOf(left.date, right.date)
            val weights = WeightTrend.dailyValues(measurements, MeasurementType.WEIGHT)
            val waists = WeightTrend.dailyValues(measurements, MeasurementType.WAIST)
            return PhotoComparison(
                left = left,
                right = right,
                weight = change(older, newer) { weights.weekUpTo(it) ?: weights.nearest(it) },
                waist = change(older, newer) { day ->
                    WeightTrend.nearest(waists, day, WAIST_REACH_DAYS)?.let { Reading(it.value, setOf(it.key)) }
                },
                days = ChronoUnit.DAYS.between(older, newer),
            )
        }

        private fun change(older: LocalDate, newer: LocalDate, read: (LocalDate) -> Reading?): PhotoChange {
            val before = read(older)
            val after = read(newer)
            return when {
                before == null || after == null -> PhotoChange(
                    missing = setOfNotNull(older.takeIf { before == null }, newer.takeIf { after == null }),
                )
                before.days == after.days -> PhotoChange()
                else -> PhotoChange(
                    value = after.value - before.value,
                    nearest = listOf(older to before, newer to after)
                        .filter { (_, reading) -> reading.isNearest }
                        .associate { (day, reading) -> day to reading.days.single() },
                )
            }
        }

        private fun SortedMap<LocalDate, Double>.weekUpTo(day: LocalDate): Reading? =
            WeightTrend.weekAverage(this, day)?.let { average ->
                Reading(average, keys.filterTo(HashSet()) { it > day.minusDays(WeightTrend.DAYS_IN_WEEK) && it <= day })
            }

        private fun SortedMap<LocalDate, Double>.nearest(day: LocalDate): Reading? =
            WeightTrend.nearest(this, day, WeightTrend.NEAREST_WEIGHT_DAYS)
                ?.let { Reading(it.value, setOf(it.key), isNearest = true) }
    }

    /** A photo's day in numbers, and the [days] with the entries behind it. */
    private class Reading(val value: Double, val days: Set<LocalDate>, val isNearest: Boolean = false)
}

/** What changed between two photos. Without a [value] and nothing [missing], both have the same entry behind them. */
@Immutable
data class PhotoChange(
    val value: Double? = null,
    /** The photos' days without an entry near them, the older one first. */
    val missing: Set<LocalDate> = emptySet(),
    /** Photos' days to the day of the weigh-in that stands in for them, which makes [value] approximate. */
    val nearest: Map<LocalDate, LocalDate> = emptyMap(),
)
