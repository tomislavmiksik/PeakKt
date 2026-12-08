package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.data.local.entity.HealthSnapshot
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import java.time.LocalDate

interface HealthConnectRepository {
    suspend fun isAvailable(): Boolean
    suspend fun hasAllPermissions(): Boolean
    fun getRequiredPermissions(): Set<String>

    /** Current connection status. Throws when Health Connect can't be reached. */
    suspend fun getStatus(): HealthConnectStatus

    /** True if [granted] (a permission-request result) lets Peak read steps. */
    fun isConnected(granted: Set<String>): Boolean

    /**
     * Today's totals. Record types the user didn't grant read as zero or null; a failed read
     * throws, so a failed sync isn't mistaken for a day without data.
     */
    suspend fun getTodaySnapshot(): HealthSnapshot
    suspend fun getStepsForDate(date: LocalDate): Long

    /** Steps per day for [startDate]..[endDate], zero for days without data. Throws on failure. */
    suspend fun getStepsForDateRange(startDate: LocalDate, endDate: LocalDate): Map<LocalDate, Long>

    /**
     * Exercise sessions that started on [startDate]..[endDate], newest first. Empty without the
     * exercise permission; throws on failure.
     */
    suspend fun getExerciseSessions(startDate: LocalDate, endDate: LocalDate): List<ExerciseSession>

    suspend fun getActiveCaloriesForDate(date: LocalDate): Long
    suspend fun getActiveCaloriesForDateRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Map<LocalDate, Long>
}
