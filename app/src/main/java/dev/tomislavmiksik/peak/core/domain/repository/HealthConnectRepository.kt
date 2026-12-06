package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.data.local.entity.HealthSnapshot
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import java.time.LocalDate

interface HealthConnectRepository {
    suspend fun isAvailable(): Boolean
    suspend fun hasAllPermissions(): Boolean
    fun getRequiredPermissions(): Set<String>

    /**
     * Current connection status. Unlike the data reads, this throws when Health Connect can't be
     * reached, so callers can tell a failed sync apart from a day without data.
     */
    suspend fun getStatus(): HealthConnectStatus

    /** True if [granted] (a permission-request result) lets Peak read steps. */
    fun isConnected(granted: Set<String>): Boolean

    suspend fun getTodaySnapshot(): HealthSnapshot
    suspend fun getStepsForDate(date: LocalDate): Long
    suspend fun getStepsForDateRange(startDate: LocalDate, endDate: LocalDate): Map<LocalDate, Long>
    /** Exercise sessions that started on [startDate]..[endDate], newest first. */
    suspend fun getExerciseSessions(startDate: LocalDate, endDate: LocalDate): List<ExerciseSession>

    suspend fun getActiveCaloriesForDate(date: LocalDate): Long
    suspend fun getActiveCaloriesForDateRange(
        startDate: LocalDate,
        endDate: LocalDate,
    ): Map<LocalDate, Long>
}
