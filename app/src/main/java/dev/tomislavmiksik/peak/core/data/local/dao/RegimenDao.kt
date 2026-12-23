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
@Suppress("TooManyFunctions") // The transactions and the single queries they are made of.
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
     * Other blocks or calories for a stored Training or Rest, or other block sizes, are dated today
     * (TOM-125); their first ones aren't a change.
     */
    @Transaction
    suspend fun save(regimen: Regimen, dayTypes: List<DayType>, today: LocalDate) {
        val isChange = dayTypes.any { it.changesTargets(getDayType(it.id)) } || changesSizes(regimen)
        upsertRegimen(if (isChange) regimen.copy(targetsChangedOn = today) else regimen)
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
                        kcal = dayType.calcKcal,
                    )
                )
            }
        }
    }

    /** Puts back day types read earlier, with [regimen]'s own date of the last change (Undo, TOM-125). */
    @Transaction
    suspend fun restore(regimen: Regimen, dayTypes: List<DayType>, today: LocalDate) {
        save(regimen, dayTypes, today)
        upsertRegimen(regimen)
    }

    /** True when [regimen] has other block sizes than the stored ones, and there are blocks they change. */
    suspend fun changesSizes(regimen: Regimen): Boolean {
        val stored = getRegimen() ?: return false
        val sameSizes = stored.proteinBlockGrams == regimen.proteinBlockGrams &&
            stored.carbBlockGrams == regimen.carbBlockGrams && stored.fatBlockGrams == regimen.fatBlockGrams
        return !sameSizes && (getDayType(DayType.TRAINING) != null || getDayType(DayType.REST) != null)
    }

    /**
     * Block sizes alone: today's target keeps its day type and blocks and takes the new sizes;
     * past dates never change.
     */
    @Transaction
    suspend fun saveBlockSizes(regimen: Regimen, today: LocalDate) {
        upsertRegimen(if (changesSizes(regimen)) regimen.copy(targetsChangedOn = today) else regimen)
        val target = getTargetByDate(today) ?: return
        upsertTarget(
            target.copy(
                proteinBlockGrams = regimen.proteinBlockGrams,
                carbBlockGrams = regimen.carbBlockGrams,
                fatBlockGrams = regimen.fatBlockGrams,
            )
        )
    }

    /**
     * Deletes a day type (TOM-105). Its weekdays move to Rest (or are unscheduled when there is no
     * Rest yet), and today, if it uses the type, takes Rest's blocks. Past dates keep their blocks;
     * the foreign key only clears their day type.
     */
    @Transaction
    suspend fun deleteDayType(id: String, today: LocalDate) {
        val rest = getDayType(DayType.REST)
        if (rest != null) moveScheduleTo(from = id, to = rest.id)
        val target = getTargetSync(today, id)
        if (target != null && rest != null) {
            upsertTarget(
                target.copy(
                    dayTypeId = rest.id,
                    proteinBlocks = rest.proteinBlocks,
                    carbBlocks = rest.carbBlocks,
                    fatBlocks = rest.fatBlocks,
                    kcal = rest.calcKcal,
                )
            )
        }
        deleteDayTypeById(id)
    }

    @Query("SELECT * FROM regimen WHERE id = ${Regimen.SINGLE_ROW_ID}")
    suspend fun getRegimen(): Regimen?

    @Query("SELECT * FROM day_type WHERE id = :id")
    suspend fun getDayType(id: String): DayType?

    @Query("UPDATE week_schedule SET dayTypeId = :to WHERE dayTypeId = :from")
    suspend fun moveScheduleTo(from: String, to: String)

    @Query("DELETE FROM day_type WHERE id = :id")
    suspend fun deleteDayTypeById(id: String)

    @Query("SELECT * FROM daily_target WHERE date = :date")
    suspend fun getTargetByDate(date: LocalDate): DailyTarget?

    @Query("SELECT * FROM daily_target WHERE date = :date AND dayTypeId = :dayTypeId")
    suspend fun getTargetSync(date: LocalDate, dayTypeId: String): DailyTarget?

    @Upsert
    suspend fun upsertTarget(target: DailyTarget)
}

/** Training or Rest with other blocks or calories than [stored]; false for its first ones. */
private fun DayType.changesTargets(stored: DayType?): Boolean {
    if (stored == null || (id != DayType.TRAINING && id != DayType.REST)) return false
    return proteinBlocks != stored.proteinBlocks || carbBlocks != stored.carbBlocks ||
        fatBlocks != stored.fatBlocks || calcKcal != stored.calcKcal
}
