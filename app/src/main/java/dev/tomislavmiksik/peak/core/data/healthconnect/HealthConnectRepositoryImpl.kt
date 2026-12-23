package dev.tomislavmiksik.peak.core.data.healthconnect

import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Percentage
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dev.tomislavmiksik.peak.core.data.local.entity.HealthSnapshot
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.SessionRecording
import dev.tomislavmiksik.peak.core.domain.WorkoutRule
import dev.tomislavmiksik.peak.core.domain.model.BodyAccess
import dev.tomislavmiksik.peak.core.domain.model.HealthBodyRecord
import dev.tomislavmiksik.peak.core.domain.model.PEAK_CLIENT_RECORD_PREFIX
import dev.tomislavmiksik.peak.core.domain.model.ExerciseCategory
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import java.time.ZoneId
import kotlin.reflect.KClass
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import javax.inject.Singleton

/**
 * Health connect repository impl
 *
 * @property clientWrapper
 * @constructor Create empty Health connect repository impl
 */
@Suppress("TooManyFunctions")
@Singleton
class HealthConnectRepositoryImpl @Inject constructor(
    private val clientWrapper: HealthConnectClientWrapper,
) : HealthConnectRepository {

    // Health Connect throws a mix of SecurityException, RemoteException, IOException and
    // IllegalStateException. Only the legacy per-day reads fall back to a default; the reads
    // Home uses let failures through, so a failed sync isn't shown as a day without data.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun <T> safeRead(default: T, block: suspend () -> T): T {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("HealthConnect", "Read failed", e)
            default
        }
    }

    private data class ActivityAggregates(
        val steps: Long = 0,
        val distance: Double = 0.0,
        val activeCalories: Double = 0.0,
        val totalCalories: Double = 0.0,
        val floors: Long = 0,
    )

    private val client get() = clientWrapper.healthConnectClient
    private val zone get() = ZoneId.systemDefault()
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")


    //region Permissions
    override suspend fun isAvailable(): Boolean = clientWrapper.isAvailable()

    override suspend fun hasAllPermissions(): Boolean {
        return safeRead(default = false) {
            val granted = client.permissionController.getGrantedPermissions()
            HealthConnectClientWrapper.PERMISSIONS.all { it in granted }
        }
    }

    override fun getRequiredPermissions(): Set<String> = HealthConnectClientWrapper.PERMISSIONS

    override suspend fun getStatus(): HealthConnectStatus {
        if (clientWrapper.getSdkStatus() != HealthConnectClient.SDK_AVAILABLE) {
            return HealthConnectStatus.NotInstalled
        }
        val granted = client.permissionController.getGrantedPermissions()
        return if (isConnected(granted)) {
            HealthConnectStatus.Connected
        } else {
            HealthConnectStatus.NoPermission
        }
    }

    override fun isConnected(granted: Set<String>): Boolean =
        HealthConnectClientWrapper.STEPS_PERMISSION in granted
    //endregion

    //region Data collection and aggregation
    override suspend fun getTodaySnapshot(): HealthSnapshot {
        val now = Instant.now()
        val startOfDay = LocalDate.now().atStartOfDay(zone).toInstant()
        val yesterday = now.minus(1, ChronoUnit.DAYS)
        val granted = client.permissionController.getGrantedPermissions()

        val activityData = getActivityAggregates(startOfDay, now, granted)
        val workouts = if (granted.canRead<ExerciseSessionRecord>()) {
            getWorkoutsInRange(startOfDay, now)
        } else {
            emptyList()
        }
        val sleep = if (granted.canRead<SleepSessionRecord>()) getLatestSleep(yesterday, now) else null
        val heartRate = if (granted.canRead<HeartRateRecord>()) getLatestHeartRate(yesterday, now) else null

        return HealthSnapshot(
            date = LocalDate.now(),
            steps = activityData.steps,
            distanceMeters = activityData.distance,
            activeCalories = activityData.activeCalories,
            totalCalories = activityData.totalCalories,
            floorsClimbed = activityData.floors,
            exerciseCount = workouts.size,
            exerciseDurationMinutes = workouts.sumOf {
                Duration.between(it.startTime, it.endTime).toMinutes()
            },
            sleepDurationMinutes = sleep?.durationMinutes ?: 0,
            sleepStartTime = sleep?.startTime,
            sleepEndTime = sleep?.endTime,
            heartRate = heartRate ?: 0,
        )
    }

    override suspend fun getStepsForDate(date: LocalDate): Long {
        val startOfDay = date.atStartOfDay(zone).toInstant()
        val endOfDay = date.plusDays(1).atStartOfDay(zone).toInstant()
        return getStepsInRange(startOfDay, endOfDay)
    }

    override suspend fun getStepsForDateRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Map<LocalDate, Long> {
        val result = mutableMapOf<LocalDate, Long>()

        val response = client.aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(
                    startTime = startDate.atStartOfDay(zone).toLocalDateTime(),
                    endTime = endDate.plusDays(1).atStartOfDay(zone).toLocalDateTime()
                ),
                timeRangeSlicer = Period.ofDays(1)
            )
        )

        response.forEach { bucket ->
            val date = bucket.startTime.atZone(zone).toLocalDate()
            val steps = bucket.result[StepsRecord.COUNT_TOTAL] ?: 0L
            result[date] = steps
        }

        // Fill in missing dates with 0
        var current = startDate
        while (!current.isAfter(endDate)) {
            result.putIfAbsent(current, 0L)
            current = current.plusDays(1)
        }

        return result
    }

    override suspend fun getExerciseSessions(
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<ExerciseSession> {
        val granted = client.permissionController.getGrantedPermissions()
        if (!granted.canRead<ExerciseSessionRecord>()) return emptyList()
        val start = startDate.atStartOfDay(zone).toInstant()
        val end = endDate.plusDays(1).atStartOfDay(zone).toInstant()
        val labels = mutableMapOf<String, String?>()
        return getWorkoutsInRange(start, end)
            .sortedByDescending { it.startTime }
            .map { record ->
                val source = record.metadata.dataOrigin.packageName
                ExerciseSession(
                    id = record.metadata.id,
                    title = record.title?.takeIf { it.isNotBlank() },
                    category = record.exerciseType.toCategory(),
                    startTime = record.startTime,
                    endTime = record.endTime,
                    sourceApp = labels.getOrPut(source) { clientWrapper.appLabel(source) },
                )
            }
    }

    private fun Int.toCategory(): ExerciseCategory = when (this) {
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING,
        ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS,
        -> ExerciseCategory.Strength

        ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING,
        -> ExerciseCategory.Walking

        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL,
        -> ExerciseCategory.Running

        ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY,
        -> ExerciseCategory.Cycling

        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL,
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE,
        ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE,
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING,
        -> ExerciseCategory.Cardio

        else -> ExerciseCategory.Other
    }

    override suspend fun getActiveCaloriesForDate(date: LocalDate): Long {
        val startOfDay = date.atStartOfDay(zone).toInstant()
        val endOfDay = date.plusDays(1).atStartOfDay(zone).toInstant()
        return getActiveCaloriesInRange(startOfDay, endOfDay).toLong()
    }

    override suspend fun getActiveCaloriesForDateRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Map<LocalDate, Long> {
        TODO("Not yet implemented")
    }

    /**
     * One aggregate call for the activity metrics the user granted. A metric without permission
     * would fail the whole call, so it is left out and reads as zero.
     */
    private suspend fun getActivityAggregates(
        startTime: Instant,
        endTime: Instant,
        granted: Set<String>,
    ): ActivityAggregates {
        val metrics = buildSet<AggregateMetric<*>> {
            if (granted.canRead<StepsRecord>()) add(StepsRecord.COUNT_TOTAL)
            if (granted.canRead<DistanceRecord>()) add(DistanceRecord.DISTANCE_TOTAL)
            if (granted.canRead<ActiveCaloriesBurnedRecord>()) {
                add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            }
            if (granted.canRead<TotalCaloriesBurnedRecord>()) add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
            if (granted.canRead<FloorsClimbedRecord>()) add(FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL)
        }
        if (metrics.isEmpty()) return ActivityAggregates()

        val response = client.aggregate(
            AggregateRequest(
                metrics = metrics,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return ActivityAggregates(
            steps = response[StepsRecord.COUNT_TOTAL] ?: 0L,
            distance = response[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0,
            activeCalories = response[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]
                ?.inKilocalories ?: 0.0,
            totalCalories = response[TotalCaloriesBurnedRecord.ENERGY_TOTAL]
                ?.inKilocalories ?: 0.0,
            floors = response[FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL]?.toLong() ?: 0L,
        )
    }

    private inline fun <reified T : Record> Set<String>.canRead(): Boolean =
        HealthPermission.getReadPermission(T::class) in this
    //endregion

    //region Aggregates
    private suspend fun getStepsInRange(startTime: Instant, endTime: Instant): Long {
        return safeRead(default = 0L) {
            val response = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
                )
            )
            response[StepsRecord.COUNT_TOTAL] ?: 0L
        }
    }

    private suspend fun getActiveCaloriesInRange(startTime: Instant, endTime: Instant): Double {
        return safeRead(default = 0.0) {
            val response = client.aggregate(
                AggregateRequest(
                    metrics = setOf(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
                )
            )
            response[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0
        }
    }

    // Records that need individual reads (no aggregate available). Only the sessions that count.
    private suspend fun getWorkoutsInRange(
        startTime: Instant,
        endTime: Instant,
    ): List<ExerciseSessionRecord> {
        val request = ReadRecordsRequest(
            recordType = ExerciseSessionRecord::class,
            timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
        )
        return client.readRecords(request).records.filter {
            WorkoutRule.isWorkout(
                recording = it.metadata.recordingMethod.toSessionRecording(),
                duration = Duration.between(it.startTime, it.endTime),
            )
        }
    }

    private fun Int.toSessionRecording(): SessionRecording = when (this) {
        Metadata.RECORDING_METHOD_ACTIVELY_RECORDED -> SessionRecording.Active
        Metadata.RECORDING_METHOD_AUTOMATICALLY_RECORDED -> SessionRecording.Automatic
        Metadata.RECORDING_METHOD_MANUAL_ENTRY -> SessionRecording.Manual
        else -> SessionRecording.Unknown
    }
    //endregion

    //region Sleep
    private data class SleepData(
        val durationMinutes: Long,
        val startTime: String,
        val endTime: String,
    )

    private suspend fun getLatestSleep(startTime: Instant, endTime: Instant): SleepData? {
        val request = ReadRecordsRequest(
            recordType = SleepSessionRecord::class,
            timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
        )
        val latestSleep = client.readRecords(request).records.maxByOrNull { it.endTime }

        return latestSleep?.let {
            val duration = Duration.between(it.startTime, it.endTime).toMinutes()
            val start = LocalTime.ofInstant(it.startTime, zone).format(timeFormatter)
            val end = LocalTime.ofInstant(it.endTime, zone).format(timeFormatter)
            SleepData(duration, start, end)
        }
    }
    //endregion

    //region Heart Rate
    private suspend fun getLatestHeartRate(startTime: Instant, endTime: Instant): Long? {
        val request = ReadRecordsRequest(
            recordType = HeartRateRecord::class,
            timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
        )
        return client.readRecords(request).records
            .maxByOrNull { it.endTime }
            ?.samples
            ?.lastOrNull()
            ?.beatsPerMinute
    }
    //endregion

    //region Weight and body fat (TOM-104)
    override suspend fun bodyAccess(): BodyAccess {
        if (clientWrapper.getSdkStatus() != HealthConnectClient.SDK_AVAILABLE) return BodyAccess.NONE
        val granted = client.permissionController.getGrantedPermissions()
        return BodyAccess(
            read = BODY_TYPES.filter { (_, kind) -> HealthPermission.getReadPermission(kind) in granted }
                .map { it.first }.toSet(),
            write = BODY_TYPES.filter { (_, kind) -> HealthPermission.getWritePermission(kind) in granted }
                .map { it.first }.toSet(),
            history = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in granted,
        )
    }

    override suspend fun readBodyRecords(type: MeasurementType, since: Instant?): List<HealthBodyRecord> {
        val filter = TimeRangeFilter.after(since ?: Instant.EPOCH)
        val result = mutableListOf<HealthBodyRecord>()
        var pageToken: String? = null
        do {
            val page = when (type) {
                MeasurementType.WEIGHT -> client.readRecords(
                    ReadRecordsRequest(WeightRecord::class, filter, pageSize = PAGE_SIZE, pageToken = pageToken),
                ).also { response ->
                    response.records.mapTo(result) { it.toBodyRecord(type, it.time, it.weight.inKilograms) }
                }

                MeasurementType.BODY_FAT -> client.readRecords(
                    ReadRecordsRequest(BodyFatRecord::class, filter, pageSize = PAGE_SIZE, pageToken = pageToken),
                ).also { response ->
                    response.records.mapTo(result) { it.toBodyRecord(type, it.time, it.percentage.value) }
                }

                else -> return emptyList()
            }
            pageToken = page.pageToken
        } while (pageToken != null)
        return result
    }

    private fun Record.toBodyRecord(type: MeasurementType, time: Instant, value: Double): HealthBodyRecord {
        val origin = metadata.dataOrigin.packageName
        return HealthBodyRecord(
            id = metadata.id,
            type = type,
            value = value,
            time = time,
            packageName = origin,
            fromPeak = origin == clientWrapper.packageName &&
                metadata.clientRecordId?.startsWith(PEAK_CLIENT_RECORD_PREFIX) == true,
        )
    }

    override suspend fun writeBodyRecord(
        type: MeasurementType,
        value: Double,
        time: Instant,
        clientRecordId: String,
        version: Long,
    ): String {
        val metadata = Metadata.manualEntry(clientRecordId = clientRecordId, clientRecordVersion = version)
        val offset = zone.rules.getOffset(time)
        val record = when (type) {
            MeasurementType.WEIGHT -> WeightRecord(
                time = time,
                zoneOffset = offset,
                weight = Mass.kilograms(value),
                metadata = metadata,
            )

            MeasurementType.BODY_FAT -> BodyFatRecord(
                time = time,
                zoneOffset = offset,
                percentage = Percentage(value),
                metadata = metadata,
            )

            else -> error("Health Connect has no record for $type")
        }
        return client.insertRecords(listOf(record)).recordIdsList.single()
    }

    override suspend fun deleteBodyRecord(type: MeasurementType, clientRecordId: String) {
        val kind = BODY_TYPES.firstOrNull { it.first == type }?.second ?: return
        client.deleteRecords(kind, recordIdsList = emptyList(), clientRecordIdsList = listOf(clientRecordId))
    }
    //endregion

    companion object {
        private const val PAGE_SIZE = 1000
        private val BODY_TYPES: List<Pair<MeasurementType, KClass<out Record>>> = listOf(
            MeasurementType.WEIGHT to WeightRecord::class,
            MeasurementType.BODY_FAT to BodyFatRecord::class,
        )
    }
}
