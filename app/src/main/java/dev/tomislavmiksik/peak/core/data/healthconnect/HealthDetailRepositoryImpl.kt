package dev.tomislavmiksik.peak.core.data.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.StepsTotal
import dev.tomislavmiksik.peak.core.domain.model.DetailAccess
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
import dev.tomislavmiksik.peak.core.domain.model.HourValue
import dev.tomislavmiksik.peak.core.domain.model.StepsDayReport
import dev.tomislavmiksik.peak.core.domain.model.StepsRangeReport
import dev.tomislavmiksik.peak.core.domain.repository.HealthDetailRepository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

@Singleton
class HealthDetailRepositoryImpl @Inject constructor(
    private val clientWrapper: HealthConnectClientWrapper,
    private val clock: Clock,
) : HealthDetailRepository {

    private val client get() = clientWrapper.healthConnectClient

    override suspend fun access(metric: HealthMetric): DetailAccess {
        if (clientWrapper.getSdkStatus() != HealthConnectClient.SDK_AVAILABLE) return DetailAccess.NotInstalled
        val granted = granted()
        return if (HealthPermission.getReadPermission(metric.records.first()) in granted) {
            DetailAccess.Granted(history = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in granted)
        } else {
            DetailAccess.NoPermission
        }
    }

    override fun permissions(metric: HealthMetric): Set<String> =
        metric.records.map { HealthPermission.getReadPermission(it) }.toSet() +
            HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY

    //region Steps
    override suspend fun stepsOn(day: LocalDate): StepsDayReport {
        // The same total Home reads, so the numbers agree.
        val total = client.aggregate(AggregateRequest(stepsMetrics(), instants(day))).toStepsTotal()
        val hours = hours(day, StepsRecord.COUNT_TOTAL)
        return StepsDayReport(total, hours.map { (start, result) ->
            HourValue(start.atZone(clock.zone).toLocalTime(), result?.get(StepsRecord.COUNT_TOTAL)?.toDouble())
        })
    }

    override suspend fun stepsIn(range: DayRange): StepsRangeReport = StepsRangeReport(
        range = range,
        days = days(range, stepsMetrics()).mapNotNull { (day, result) ->
            result.toStepsTotal()?.let { day to it }
        }.toMap(),
    )

    private suspend fun stepsMetrics(): Set<AggregateMetric<*>> = buildSet {
        add(StepsRecord.COUNT_TOTAL)
        // A metric without permission would fail the whole call.
        if (HealthPermission.getReadPermission(DistanceRecord::class) in granted()) {
            add(DistanceRecord.DISTANCE_TOTAL)
        }
    }

    private fun AggregationResult.toStepsTotal(): StepsTotal? = get(StepsRecord.COUNT_TOTAL)?.let { steps ->
        StepsTotal(steps, distanceMeters = get(DistanceRecord.DISTANCE_TOTAL)?.inMeters)
    }
    //endregion

    //region Slices
    private suspend fun granted(): Set<String> = client.permissionController.getGrantedPermissions()

    /** Midnight to midnight, or to now on today: Health Connect fills hours to come with estimated calories. */
    private fun instants(day: LocalDate): TimeRangeFilter = TimeRangeFilter.between(startOf(day), endOf(day))

    private fun startOf(day: LocalDate): Instant = day.atStartOfDay(clock.zone).toInstant()

    private fun endOf(day: LocalDate): Instant {
        val start = startOf(day)
        return minOf(startOf(day.plusDays(1)), clock.instant()).coerceAtLeast(start.plusMillis(1))
    }

    /** Every hour of [day], 23 or 25 when the clocks change, with null for those without a slice. */
    private suspend fun hours(
        day: LocalDate,
        vararg metrics: AggregateMetric<*>,
    ): List<Pair<Instant, AggregationResult?>> {
        val slices = client.aggregateGroupByDuration(
            AggregateGroupByDurationRequest(metrics.toSet(), instants(day), Duration.ofHours(1)),
        ).associate { it.startTime to it.result }
        val end = startOf(day.plusDays(1))
        return generateSequence(startOf(day)) { it.plus(Duration.ofHours(1)) }
            .takeWhile { it < end }
            .map { it to slices[it] }
            .toList()
    }

    /** One slice per day of local time, so a day the clocks change is one slice too. */
    private suspend fun days(
        range: DayRange,
        metrics: Set<AggregateMetric<*>>,
    ): List<Pair<LocalDate, AggregationResult>> {
        val start = range.start.atStartOfDay()
        val end = minOf(range.end.plusDays(1).atStartOfDay(), LocalDateTime.now(clock))
        if (end <= start) return emptyList()
        return client.aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(metrics, TimeRangeFilter.between(start, end), Period.ofDays(1)),
        ).map { it.startTime.toLocalDate() to it.result }
    }
    //endregion

    /** What each screen reads; it can't show anything without the first. */
    private val HealthMetric.records: List<KClass<out Record>>
        get() = when (this) {
            HealthMetric.Steps -> listOf(StepsRecord::class, DistanceRecord::class)
        }
}
