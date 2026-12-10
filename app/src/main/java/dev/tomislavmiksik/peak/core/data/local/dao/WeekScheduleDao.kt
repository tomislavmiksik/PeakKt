package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.tomislavmiksik.peak.core.data.local.entity.WeekSchedule
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek

@Dao
interface WeekScheduleDao {

    @Query("SELECT * FROM week_schedule")
    fun observeAll(): Flow<List<WeekSchedule>>

    /** Sets the weekday's day type; a weekday has at most one. */
    @Upsert
    suspend fun set(entry: WeekSchedule)

    /** Unschedules the weekday. */
    @Query("DELETE FROM week_schedule WHERE dayOfWeek = :dayOfWeek")
    suspend fun clear(dayOfWeek: DayOfWeek)
}
