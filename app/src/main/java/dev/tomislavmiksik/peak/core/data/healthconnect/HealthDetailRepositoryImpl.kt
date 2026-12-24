package dev.tomislavmiksik.peak.core.data.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.StepsTotal
import dev.tomislavmiksik.peak.core.domain.model.DetailAccess
import dev.tomislavmiksik.peak.core.domain.model.EnergyDayReport
import dev.tomislavmiksik.peak.core.domain.model.EnergyRangeReport
import dev.tomislavmiksik.peak.core.domain.model.EnergyTotal
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
import dev.tomislavmiksik.peak.core.domain.model.HeartDayReport
import dev.tomislavmiksik.peak.core.domain.model.HeartHour
import dev.tomislavmiksik.peak.core.domain.model.HeartRangeReport
import dev.tomislavmiksik.peak.core.domain.model.HeartRates
import dev.tomislavmiksik.peak.core.domain.model.HeartReading
import dev.tomislavmiksik.peak.core.domain.model.HourValue
import dev.tomislavmiksik.peak.core.domain.model.SleepDayReport
import dev.tomislavmiksik.peak.core.domain.model.SleepNight
import dev.tomislavmiksik.peak.core.domain.model.SleepRangeReport
import dev.tomislavmiksik.peak.core.domain.model.SleepStage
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

@Suppress("TooManyFunctions")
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
        val hours = hours(day, setOf(StepsRecord.COUNT_TOTAL))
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

    //region Sleep
    override suspend fun sleepOn(day: LocalDate): SleepDayReport =
        SleepDayReport(nights(DayRange(day, day))[day])

    override suspend fun sleepIn(range: DayRange): SleepRangeReport = SleepRangeReport(range, nights(range))

    /** The last sleep that ended on each day, which is also what Home shows once the day has one. */
    private suspend fun nights(range: DayRange): Map<LocalDate, SleepNight> {
        // Health Connect finds sessions by their start, and a night starts the day before.
        val filter = TimeRangeFilter.between(startOf(range.start.minusDays(1)), endOf(range.end))
        val sessions = mutableListOf<SleepSessionRecord>()
        var pageToken: String? = null
        do {
            val page = client.readRecords(
                ReadRecordsRequest(SleepSessionRecord::class, filter, pageToken = pageToken),
            )
            sessions += page.records
            pageToken = page.pageToken
        } while (pageToken != null)
        return sessions.groupBy { it.endTime.atZone(clock.zone).toLocalDate() }
            .filterKeys { it in range }
            .mapValues { (_, ended) -> ended.maxBy { it.endTime }.toNight() }
    }

    private fun SleepSessionRecord.toNight() = SleepNight(
        start = startTime.atZone(clock.zone).toLocalDateTime(),
        end = endTime.atZone(clock.zone).toLocalDateTime(),
        length = Duration.between(startTime, endTime),
        stages = stages.mapNotNull { stage ->
            SLEEP_STAGES[stage.stage]?.let { it to Duration.between(stage.startTime, stage.endTime) }
        }.groupBy({ it.first }, { it.second })
            .mapValues { (_, lengths) -> lengths.fold(Duration.ZERO, Duration::plus) }
            // Only "awake" says when the person got up, not how they slept.
            .takeIf { found -> found.keys.any { it != SleepStage.Awake } }
            .orEmpty(),
    )
    //endregion

    //region Heart rate
    override suspend fun heartRateOn(day: LocalDate): HeartDayReport {
        val rates = client.aggregate(AggregateRequest(HEART_METRICS, instants(day))).toHeartRates()
        // A record holds many readings and may have started the day before.
        val latest = if (rates == null) null else {
            client.latestHeartRate(startOf(day.minusDays(1)), endOf(day))?.takeIf { it.time >= startOf(day) }
        }
        return HeartDayReport(
            rates = rates,
            latest = latest?.let { HeartReading(it.time.atZone(clock.zone).toLocalTime(), it.beatsPerMinute) },
            hours = hours(day, HEART_METRICS).map { (start, result) ->
                HeartHour(start.atZone(clock.zone).toLocalTime(), result?.toHeartRates())
            },
        )
    }

    override suspend fun heartRateIn(range: DayRange): HeartRangeReport = HeartRangeReport(
        range = range,
        days = days(range, HEART_METRICS).mapNotNull { (day, result) ->
            result.toHeartRates()?.let { day to it }
        }.toMap(),
    )

    private fun AggregationResult.toHeartRates(): HeartRates? {
        val average = get(HeartRateRecord.BPM_AVG) ?: return null
        return HeartRates(
            average = average,
            lowest = get(HeartRateRecord.BPM_MIN) ?: average,
            highest = get(HeartRateRecord.BPM_MAX) ?: average,
        )
    }
    //endregion

    //region Energy
    override suspend fun energyOn(day: LocalDate): EnergyDayReport {
        val result = client.aggregate(AggregateRequest(energyMetrics(), instants(day)))
        val isEstimate = !result.isRecorded
        val isToday = day == LocalDate.now(clock)
        return EnergyDayReport(
            total = if (isEstimate && !isToday) null else result.toEnergyTotal(),
            isEstimate = isEstimate,
        )
    }

    override suspend fun energyIn(range: DayRange): EnergyRangeReport = EnergyRangeReport(
        range = range,
        days = days(range, energyMetrics()).mapNotNull { (day, result) ->
            if (isEnergyRecorded(day, result)) result.toEnergyTotal()?.let { day to it } else null
        }.toMap(),
    )

    /** A slice names the sources of the whole range, so a day without active calories is asked about alone. */
    private suspend fun isEnergyRecorded(day: LocalDate, slice: AggregationResult): Boolean = when {
        !slice.isRecorded -> false
        slice[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL] != null -> true
        else -> client.aggregate(AggregateRequest(energyMetrics(), instants(day))).isRecorded
    }

    private suspend fun energyMetrics(): Set<AggregateMetric<*>> = buildSet {
        add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
        if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in granted()) {
            add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
        }
    }

    /** Health Connect gives a total for any time, from a body's needs at rest; without an app it's a guess. */
    private val AggregationResult.isRecorded: Boolean get() = dataOrigins.isNotEmpty()

    private fun AggregationResult.toEnergyTotal(): EnergyTotal? =
        get(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.let { total ->
            EnergyTotal(
                total = total.inKilocalories,
                active = get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories,
            )
        }
    //endregion

    override suspend fun dayOnHome(metric: HealthMetric): LocalDate {
        val now = clock.instant()
        val latest = when (metric) {
            HealthMetric.Sleep -> client.latestSleep(now)?.endTime
            HealthMetric.HeartRate -> client.latestHeartRate(now)?.time
            HealthMetric.Steps, HealthMetric.Energy -> null
        }
        return latest?.atZone(clock.zone)?.toLocalDate() ?: LocalDate.now(clock)
    }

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
        metrics: Set<AggregateMetric<*>>,
    ): List<Pair<Instant, AggregationResult?>> {
        val slices = client.aggregateGroupByDuration(
            AggregateGroupByDurationRequest(metrics, instants(day), Duration.ofHours(1)),
        ).associate { it.startTime to it.result }
        val end = startOf(day.plusDays(1))
        return generateSequence(startOf(day)) { it.plus(Duration.ofHours(1)) }
            .takeWhile { it < end }
            .map { it to slices[it] }
            .toList()
    }

    /**
     * One slice per day of local time, so a day the clocks change is one slice too. It starts a day early:
     * Health Connect leaves a day's calories out of the first slice when they were recorded from midnight on.
     */
    private suspend fun days(
        range: DayRange,
        metrics: Set<AggregateMetric<*>>,
    ): List<Pair<LocalDate, AggregationResult>> {
        val start = range.start.minusDays(1).atStartOfDay()
        val end = minOf(range.end.plusDays(1).atStartOfDay(), LocalDateTime.now(clock))
        if (end <= range.start.atStartOfDay()) return emptyList()
        return client.aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(metrics, TimeRangeFilter.between(start, end), Period.ofDays(1)),
        ).map { it.startTime.toLocalDate() to it.result }.filter { (day, _) -> day in range }
    }
    //endregion

    /** What each screen reads; it can't show anything without the first. */
    private val HealthMetric.records: List<KClass<out Record>>
        get() = when (this) {
            HealthMetric.Steps -> listOf(StepsRecord::class, DistanceRecord::class)
            HealthMetric.Sleep -> listOf(SleepSessionRecord::class)
            HealthMetric.HeartRate -> listOf(HeartRateRecord::class)
            HealthMetric.Energy -> listOf(TotalCaloriesBurnedRecord::class, ActiveCaloriesBurnedRecord::class)
        }

    private companion object {
        val HEART_METRICS = setOf(HeartRateRecord.BPM_AVG, HeartRateRecord.BPM_MIN, HeartRateRecord.BPM_MAX)
        val SLEEP_STAGES = mapOf(
            SleepSessionRecord.STAGE_TYPE_DEEP to SleepStage.Deep,
            SleepSessionRecord.STAGE_TYPE_LIGHT to SleepStage.Light,
            SleepSessionRecord.STAGE_TYPE_REM to SleepStage.Rem,
            SleepSessionRecord.STAGE_TYPE_AWAKE to SleepStage.Awake,
            SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED to SleepStage.Awake,
            SleepSessionRecord.STAGE_TYPE_OUT_OF_BED to SleepStage.Awake,
        )
    }
}
