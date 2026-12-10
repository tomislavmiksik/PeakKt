package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import kotlinx.coroutines.flow.Flow

@Dao
interface RegimenDao {

    @Query("SELECT * FROM regimen WHERE id = ${Regimen.SINGLE_ROW_ID}")
    fun observeRegimen(): Flow<Regimen?>

    @Query("SELECT * FROM day_type ORDER BY sortOrder")
    fun observeDayTypes(): Flow<List<DayType>>

    @Upsert
    suspend fun upsertRegimen(regimen: Regimen)

    @Upsert
    suspend fun upsertDayTypes(dayTypes: List<DayType>)

    /** Block sizes and day types are saved together, or not at all. */
    @Transaction
    suspend fun save(regimen: Regimen, dayTypes: List<DayType>) {
        upsertRegimen(regimen)
        upsertDayTypes(dayTypes)
    }
}
