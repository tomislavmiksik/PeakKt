package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.compose.runtime.Immutable
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Two photos next to each other, and what changed from the older one's day to the newer one's. */
@Immutable
data class PhotoComparison(
    val left: StoredPhoto,
    val right: StoredPhoto,
    /** The 7-day average on the newer day minus the older's; null without both. */
    val weightChangeKg: Double?,
    /** The waist entry nearest to each day; null without two different ones. */
    val waistChangeCm: Double?,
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
            val weightBefore = WeightTrend.weekAverage(weights, older)
            val weightAfter = WeightTrend.weekAverage(weights, newer)
            val waists = WeightTrend.dailyValues(measurements, MeasurementType.WAIST)
            val waistBefore = waists.nearest(older)
            val waistAfter = waists.nearest(newer)
            val isSameDay = older == newer
            return PhotoComparison(
                left = left,
                right = right,
                weightChangeKg = if (weightBefore == null || weightAfter == null || isSameDay) {
                    null
                } else {
                    weightAfter - weightBefore
                },
                waistChangeCm = if (waistBefore == null || waistAfter == null || waistBefore.key == waistAfter.key) {
                    null
                } else {
                    waistAfter.value - waistBefore.value
                },
                days = ChronoUnit.DAYS.between(older, newer),
            )
        }

        private fun Map<LocalDate, Double>.nearest(day: LocalDate): Map.Entry<LocalDate, Double>? =
            entries.minByOrNull { abs(ChronoUnit.DAYS.between(it.key, day)) }
                ?.takeIf { abs(ChronoUnit.DAYS.between(it.key, day)) <= WAIST_REACH_DAYS }
    }
}
