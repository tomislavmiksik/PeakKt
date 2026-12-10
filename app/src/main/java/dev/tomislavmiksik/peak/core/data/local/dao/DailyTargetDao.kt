package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DailyTargetDao {

    @Query("SELECT * FROM daily_target WHERE date = :date")
    fun observeByDate(date: LocalDate): Flow<DailyTarget?>

    /** Writes the date's target only when there is none yet; an existing day is never overwritten. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(target: DailyTarget)

    @Upsert
    suspend fun upsert(target: DailyTarget)
}
