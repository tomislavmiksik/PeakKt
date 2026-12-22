package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

// One query per question Progress, Home and the sync ask; splitting the table's DAO would not help.
@Suppress("TooManyFunctions")
@Dao
interface MeasurementDao {

    // Queries by type
    @Query("SELECT * FROM measurement WHERE type = :type ORDER BY timestamp DESC")
    fun getByType(type: MeasurementType): Flow<List<Measurement>>

    @Query("SELECT * FROM measurement WHERE type = :type ORDER BY timestamp DESC")
    suspend fun getByTypeSync(type: MeasurementType): List<Measurement>

    @Query("SELECT * FROM measurement WHERE type = :type ORDER BY timestamp DESC LIMIT 1")
    fun getLatest(type: MeasurementType): Flow<Measurement?>

    @Query("SELECT * FROM measurement WHERE type = :type ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestSync(type: MeasurementType): Measurement?

    @Query("SELECT * FROM measurement WHERE type = :type ORDER BY timestamp ASC LIMIT 1")
    fun getFirst(type: MeasurementType): Flow<Measurement?>

    @Query("SELECT * FROM measurement WHERE type = :type ORDER BY timestamp ASC LIMIT 1")
    suspend fun getFirstSync(type: MeasurementType): Measurement?

    // Queries by date
    @Query("SELECT * FROM measurement WHERE date = :date")
    fun getByDate(date: LocalDate): Flow<List<Measurement>>

    @Query("SELECT * FROM measurement WHERE date = :date AND type = :type")
    suspend fun getByDateAndType(date: LocalDate, type: MeasurementType): Measurement?

    // Health Connect
    @Query("SELECT * FROM measurement WHERE healthConnectId = :hcId LIMIT 1")
    suspend fun getByHealthConnectId(hcId: String): Measurement?

    @Query("UPDATE measurement SET healthConnectId = :hcId WHERE id = :id")
    suspend fun updateHealthConnectId(id: Long, hcId: String)

    // Progress and sync (TOM-104)
    @Query("SELECT * FROM measurement ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<Measurement>>

    /** Peak's own entry of [date] (`sourceApp` null), as against copies of other apps' records. */
    @Query("SELECT * FROM measurement WHERE date = :date AND type = :type AND sourceApp IS NULL LIMIT 1")
    suspend fun getOwn(date: LocalDate, type: MeasurementType): Measurement?

    /** Rows that came from or went to Health Connect, measured at or after [since]. */
    @Query("SELECT * FROM measurement WHERE type = :type AND healthConnectId IS NOT NULL AND timestamp >= :since")
    suspend fun getLinkedSince(type: MeasurementType, since: Instant): List<Measurement>

    /** Peak's own entries of [types] that aren't in Health Connect yet. */
    @Query("SELECT * FROM measurement WHERE sourceApp IS NULL AND healthConnectId IS NULL AND type IN (:types)")
    suspend fun getUnlinked(types: List<MeasurementType>): List<Measurement>

    /** Every row on the days [from] to [to], whatever its source (the Hevy import, TOM-150). */
    @Query("SELECT * FROM measurement WHERE date BETWEEN :from AND :to")
    suspend fun getBetween(from: LocalDate, to: LocalDate): List<Measurement>

    @Query("DELETE FROM measurement WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    // All measurements (for export)
    @Query("SELECT * FROM measurement ORDER BY timestamp DESC")
    suspend fun getAllSync(): List<Measurement>

    // CRUD
    @Insert
    suspend fun insert(measurement: Measurement): Long

    @Update
    suspend fun update(measurement: Measurement)

    @Delete
    suspend fun delete(measurement: Measurement)
}
