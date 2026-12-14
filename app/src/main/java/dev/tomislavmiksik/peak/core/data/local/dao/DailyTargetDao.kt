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

    /** Targets stored for [from] to [to], both included; dates without one are missing. */
    @Query("SELECT * FROM daily_target WHERE date BETWEEN :from AND :to ORDER BY date")
    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<DailyTarget>>

    /** The first date with a stored target: the day the app was first used. Null before that. */
    @Query("SELECT MIN(date) FROM daily_target")
    fun observeFirstDate(): Flow<LocalDate?>

    /** Writes the date's target only when there is none yet; an existing day is never overwritten. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(target: DailyTarget)

    @Upsert
    suspend fun upsert(target: DailyTarget)
}
