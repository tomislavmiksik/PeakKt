package dev.tomislavmiksik.peak.ui.progress

import androidx.compose.runtime.Immutable
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.BODY_LENGTH_TYPES
import java.time.LocalDate

/** The weight card: everything in kg and %, converted when shown. */
@Immutable
data class WeightSummary(
    /** The 7-day average ending today, or ending on the last weigh-in when this week has none. */
    val averageKg: Double,
    /** Average minus the first weigh-in Peak holds; null with weigh-ins on one day only. */
    val sinceStartKg: Double?,
    /** This 7-day average against the 7 days before, in percent. */
    val weekChangePercent: Double?,
    val goalKg: Double?,
    /** Average minus goal, as a distance (never negative). */
    val toGoalKg: Double?,
    val bodyFatPercent: Double?,
    /** Weekly averages, oldest first; null for weeks without a weigh-in. */
    val weeks: List<Double?>,
)

/** One body length on the measurements card, in cm. */
@Immutable
data class LengthRow(
    val type: MeasurementType,
    val latestCm: Double?,
    /** Latest minus the entry before it; null without two. */
    val changeCm: Double?,
)

@Immutable
data class LengthsSummary(
    val rows: List<LengthRow>,
    /** The day of the latest length entry; null without any. */
    val lastDate: LocalDate?,
)

/** What Progress shows, worked out from every measurement and the goal weight. */
@Immutable
data class ProgressData(
    val weight: WeightSummary?,
    val bodyFatPercent: Double?,
    val lengths: LengthsSummary,
    val latestWeightKg: Double?,
    val latestLengthsCm: Map<MeasurementType, Double>,
) {
    /** Nothing logged or read yet: the first-day state. */
    val isEmpty: Boolean get() = weight == null && bodyFatPercent == null && lengths.lastDate == null
}

fun buildProgress(measurements: List<Measurement>, today: LocalDate, goalKg: Double?): ProgressData {
    val weights = WeightTrend.dailyValues(measurements, MeasurementType.WEIGHT)
    val bodyFat = WeightTrend.latest(measurements, MeasurementType.BODY_FAT)?.value?.toDouble()
    val weight = if (weights.isEmpty()) {
        null
    } else {
        val end = if (WeightTrend.weekAverage(weights, today) != null) today else weights.lastKey()
        val average = WeightTrend.weekAverage(weights, end) ?: weights.getValue(weights.lastKey())
        WeightSummary(
            averageKg = average,
            sinceStartKg = (average - weights.getValue(weights.firstKey())).takeIf { weights.size > 1 },
            weekChangePercent = WeightTrend.weekChangePercent(weights, end),
            goalKg = goalKg,
            toGoalKg = goalKg?.let { kotlin.math.abs(average - it) },
            bodyFatPercent = bodyFat,
            weeks = WeightTrend.weeklyAverages(weights, today),
        )
    }
    val lengthRows = BODY_LENGTH_TYPES.map { type ->
        val daily = WeightTrend.dailyValues(measurements, type)
        val values = daily.values.toList()
        LengthRow(
            type = type,
            latestCm = values.lastOrNull(),
            changeCm = if (values.size > 1) values.last() - values[values.size - 2] else null,
        )
    }
    val lastLengthDate = measurements.filter { it.type in BODY_LENGTH_TYPES }.maxOfOrNull { it.date }
    return ProgressData(
        weight = weight,
        bodyFatPercent = bodyFat,
        lengths = LengthsSummary(lengthRows, lastLengthDate),
        latestWeightKg = WeightTrend.latest(measurements, MeasurementType.WEIGHT)?.value?.toDouble(),
        latestLengthsCm = lengthRows.mapNotNull { row -> row.latestCm?.let { row.type to it } }.toMap(),
    )
}
