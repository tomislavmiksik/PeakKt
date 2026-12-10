package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import dev.tomislavmiksik.peak.core.data.local.entity.DailyTarget
import dev.tomislavmiksik.peak.core.data.local.entity.DayType
import dev.tomislavmiksik.peak.core.data.local.entity.Regimen
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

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

    /**
     * Deleting a day type unschedules its weekdays and clears it on daily targets (the foreign
     * keys' CASCADE and SET NULL). Must stay an UPDATE-on-conflict upsert above: REPLACE would
     * delete the row first and fire the CASCADE every time the regimen is saved.
     */
    @Delete
    suspend fun deleteDayTypes(dayTypes: List<DayType>)

    /**
     * Block sizes and day types are saved together, or not at all. Today's daily target is
     * rewritten too when its day type is one being saved; past dates never change (TOM-98).
     */
    @Transaction
    suspend fun save(regimen: Regimen, dayTypes: List<DayType>, today: LocalDate) {
        upsertRegimen(regimen)
        upsertDayTypes(dayTypes)
        for (dayType in dayTypes) {
            val target = getTargetSync(today, dayType.id)
            if (target != null) {
                upsertTarget(
                    target.copy(
                        proteinBlocks = dayType.proteinBlocks,
                        carbBlocks = dayType.carbBlocks,
                        fatBlocks = dayType.fatBlocks,
                        proteinBlockGrams = regimen.proteinBlockGrams,
                        carbBlockGrams = regimen.carbBlockGrams,
                        fatBlockGrams = regimen.fatBlockGrams,
                    )
                )
            }
        }
    }

    @Query("SELECT * FROM daily_target WHERE date = :date AND dayTypeId = :dayTypeId")
    suspend fun getTargetSync(date: LocalDate, dayTypeId: String): DailyTarget?

    @Upsert
    suspend fun upsertTarget(target: DailyTarget)
}
