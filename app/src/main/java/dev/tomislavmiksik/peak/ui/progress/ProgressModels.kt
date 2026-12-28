package dev.tomislavmiksik.peak.ui.progress

import androidx.compose.runtime.Immutable
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.BODY_LENGTH_TYPES
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import java.time.LocalDate

/** The weight card: everything in kg and %, converted when shown. */
@Immutable
data class WeightSummary(
    /** The 7-day average ending on the period's last day, or ending on the last weigh-in when this week has none. */
    val averageKg: Double,
    /** The latest day's weigh-in and its day. */
    val latestKg: Double,
    val latestDate: LocalDate,
    val goalKg: Double?,
    /** Average minus goal, as a distance (never negative). */
    val toGoalKg: Double?,
    val bodyFatPercent: Double?,
    /** Each day's weigh-in, oldest first: the chart is built from it for the period. */
    val daily: Map<LocalDate, Double>,
)

/** One body length on the measurements card, in cm. */
@Immutable
data class LengthRow(
    val type: MeasurementType,
    val latestCm: Double?,
    /** Latest minus the first one in the period; null without two. */
    val changeCm: Double?,
    /** Each day's value in the period in cm, oldest first, for the row's chart. */
    val history: Map<LocalDate, Double> = emptyMap(),
)

@Immutable
data class LengthsSummary(
    val rows: List<LengthRow>,
    /** The day of the latest length entry; null without any up to the period's last day. */
    val lastDate: LocalDate?,
    /** The first length entry comes after the period, so only the period has none. */
    val startsLater: Boolean = false,
) {
    /**
     * Measurement history has something to open: an entry up to the period's last day, or photos, whose days it lists
     * too, whatever the period (TOM-178).
     */
    fun hasHistory(hasPhotos: Boolean): Boolean = lastDate != null || hasPhotos
}

/** What Progress shows, worked out from every measurement and the goal weight. */
@Immutable
data class ProgressData(
    val weight: WeightSummary?,
    val bodyFatPercent: Double?,
    val lengths: LengthsSummary,
    val latestWeightKg: Double?,
    val latestLengthsCm: Map<MeasurementType, Double>,
    /** The first weigh-in comes after the period: [weight] is null, but not because there are none. */
    val weightStartsLater: Boolean = false,
) {
    /** Nothing logged or read yet: the first-day state. */
    val isEmpty: Boolean get() = weight == null && bodyFatPercent == null && lengths.lastDate == null
}

/**
 * Progress as of the last day of [period]: [all] measurements after it are left out. The lengths' changes and charts
 * start on its first day; the weight chart takes its own part of [WeightSummary.daily].
 */
fun buildProgress(all: List<Measurement>, period: DayRange, goalKg: Double?): ProgressData {
    val measurements = all.filter { it.date <= period.end }
    val weights = WeightTrend.dailyValues(measurements, MeasurementType.WEIGHT)
    val bodyFat = WeightTrend.latest(measurements, MeasurementType.BODY_FAT)?.value?.toDouble()
    val weight = if (weights.isEmpty()) {
        null
    } else {
        val end = if (WeightTrend.weekAverage(weights, period.end) != null) period.end else weights.lastKey()
        val average = WeightTrend.weekAverage(weights, end) ?: weights.getValue(weights.lastKey())
        WeightSummary(
            averageKg = average,
            latestKg = weights.getValue(weights.lastKey()),
            latestDate = weights.lastKey(),
            goalKg = goalKg,
            toGoalKg = goalKg?.let { kotlin.math.abs(average - it) },
            bodyFatPercent = bodyFat,
            daily = weights,
        )
    }
    val lengthRows = BODY_LENGTH_TYPES.map { type ->
        val daily = WeightTrend.dailyValues(measurements, type)
        val shown = daily.filterKeys { it in period }
        LengthRow(
            type = type,
            latestCm = daily.values.lastOrNull(),
            changeCm = shown.values.takeIf { it.size > 1 }?.let { it.last() - it.first() },
            history = shown,
        )
    }
    val lastLengthDate = measurements.filter { it.type in BODY_LENGTH_TYPES }.maxOfOrNull { it.date }
    val lengthsStartLater = lastLengthDate == null && all.any { it.type in BODY_LENGTH_TYPES }
    return ProgressData(
        weight = weight,
        bodyFatPercent = bodyFat,
        lengths = LengthsSummary(lengthRows, lastLengthDate, lengthsStartLater),
        latestWeightKg = WeightTrend.latest(measurements, MeasurementType.WEIGHT)?.value?.toDouble(),
        latestLengthsCm = lengthRows.mapNotNull { row -> row.latestCm?.let { row.type to it } }.toMap(),
        weightStartsLater = weight == null && all.any { it.type == MeasurementType.WEIGHT },
    )
}
