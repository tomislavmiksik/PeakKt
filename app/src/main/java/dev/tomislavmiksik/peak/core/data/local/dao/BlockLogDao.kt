package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface BlockLogDao {

    @Insert
    suspend fun insert(entry: BlockLog): Long

    @Delete
    suspend fun delete(entry: BlockLog)

    @Query("SELECT * FROM block_log WHERE date = :date ORDER BY timestamp")
    fun observeEntries(date: LocalDate): Flow<List<BlockLog>>

    /** The day's totals; an empty day is zeros, not null. */
    @Query(
        "SELECT COALESCE(SUM(proteinG), 0) AS proteinG, COALESCE(SUM(carbG), 0) AS carbG, " +
            "COALESCE(SUM(fatG), 0) AS fatG FROM block_log WHERE date = :date"
    )
    fun observeDayTotals(date: LocalDate): Flow<DayTotals>
}

/** A date's summed protein, carb and fat grams. */
data class DayTotals(
    val proteinG: Double,
    val carbG: Double,
    val fatG: Double,
)
