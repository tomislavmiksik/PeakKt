package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.data.local.entity.HealthSnapshot
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.BodyAccess
import dev.tomislavmiksik.peak.core.domain.model.HealthBodyRecord
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import java.time.Instant
import java.time.LocalDate

// The one door to Health Connect: activity, sleep, vitals and body measurements.
@Suppress("TooManyFunctions")
interface HealthConnectRepository {
    suspend fun isAvailable(): Boolean

    /** What Connect asks for. Only steps decide whether Peak is connected ([isConnected]). */
    fun getRequiredPermissions(): Set<String>

    /** Current connection status. Throws when Health Connect can't be reached. */
    suspend fun getStatus(): HealthConnectStatus

    /** True if [granted] (a permission-request result) lets Peak read steps. */
    fun isConnected(granted: Set<String>): Boolean

    /**
     * Today's totals. Record types the user didn't grant read as zero or null; a failed read
     * throws, so a failed sync isn't mistaken for a day without data. Its exercise count and
     * minutes are workouts, as in [getExerciseSessions]; steps, distance and calories are all.
     */
    suspend fun getTodaySnapshot(): HealthSnapshot
    suspend fun getStepsForDate(date: LocalDate): Long

    /** Steps per day for [startDate]..[endDate], zero for days without data. Throws on failure. */
    suspend fun getStepsForDateRange(startDate: LocalDate, endDate: LocalDate): Map<LocalDate, Long>

    /**
     * Workouts that started on [startDate]..[endDate], newest first: the exercise sessions that
     * count by [WorkoutRule][dev.tomislavmiksik.peak.core.domain.WorkoutRule], so short walks a
     * phone detected are left out. Empty without the exercise permission; throws on failure.
     */
    suspend fun getExerciseSessions(startDate: LocalDate, endDate: LocalDate): List<ExerciseSession>

    suspend fun getActiveCaloriesForDate(date: LocalDate): Long
    suspend fun getActiveCaloriesForDateRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Map<LocalDate, Long>

    /**
     * The newest height in Health Connect from any app, in cm, to fill in a height Peak doesn't have (TOM-140).
     * Null without one, without permission, and when the read fails: the person types it then.
     */
    suspend fun latestHeightCm(): Double?

    //region Weight and body fat (TOM-104)

    /** What Peak may read and write; [BodyAccess.NONE] without Health Connect. Throws on failure. */
    suspend fun bodyAccess(): BodyAccess

    /** Every [type] record from [since] on (all history when null), from every app. Throws on failure. */
    suspend fun readBodyRecords(type: MeasurementType, since: Instant?): List<HealthBodyRecord>

    /**
     * Writes Peak's [value] (kg or %) measured at [time], replacing Peak's record with the same
     * [clientRecordId] when [version] is newer. Returns the record's Health Connect ID. Throws on
     * failure, a missing permission included.
     */
    suspend fun writeBodyRecord(
        type: MeasurementType,
        value: Double,
        time: Instant,
        clientRecordId: String,
        version: Long,
    ): String

    /** Deletes Peak's record with [clientRecordId]. Throws on failure. */
    suspend fun deleteBodyRecord(type: MeasurementType, clientRecordId: String)
    //endregion
}
