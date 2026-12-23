package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import dev.tomislavmiksik.peak.core.data.local.entity.BlockLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface BlockLogDao {

    @Insert
    suspend fun insert(entry: BlockLog): Long

    @Delete
    suspend fun delete(entry: BlockLog)

    @Update
    suspend fun update(entry: BlockLog)

    /**
     * The date's entry that Nutrition today's −, +½ and +1 buttons change: one per day, a quick
     * add with no food (TOM-100). Saved meals (TOM-117) log only foods, so they can't be mistaken
     * for it.
     */
    @Query("SELECT * FROM block_log WHERE date = :date AND quickAdd = 1 AND foodId IS NULL ORDER BY id LIMIT 1")
    suspend fun findButtonEntry(date: LocalDate): BlockLog?

    @Query("SELECT * FROM block_log WHERE date = :date ORDER BY timestamp")
    fun observeEntries(date: LocalDate): Flow<List<BlockLog>>

    /** The date's entries with their food's names, for Logged today (TOM-116). */
    @Query(
        "SELECT block_log.*, food.name AS foodName, food.nameHr AS foodNameHr FROM block_log " +
            "LEFT JOIN food ON food.id = block_log.foodId WHERE date = :date ORDER BY timestamp, block_log.id",
    )
    fun observeEntriesWithFood(date: LocalDate): Flow<List<BlockLogWithFood>>

    /** Every entry with its food's names, for the food log export (TOM-151). */
    @Query(
        "SELECT block_log.*, food.name AS foodName, food.nameHr AS foodNameHr FROM block_log " +
            "LEFT JOIN food ON food.id = block_log.foodId ORDER BY date, timestamp, id",
    )
    suspend fun getAllWithFood(): List<BlockLogWithFood>

    /** Every date with at least one entry, for Nutrition's calendar (TOM-152). */
    @Query("SELECT DISTINCT date FROM block_log")
    fun observeLoggedDates(): Flow<List<LocalDate>>

    /** Each logged date's kcal from [from] to [to]; dates without an entry are left out (TOM-157). */
    @Query("SELECT date, SUM(kcal) AS kcal FROM block_log WHERE date BETWEEN :from AND :to GROUP BY date")
    suspend fun getKcalByDate(from: LocalDate, to: LocalDate): List<DateKcal>

    @Query("SELECT * FROM block_log WHERE id = :id")
    suspend fun getById(id: Long): BlockLog?

    /** The day's totals; an empty day is zeros, not null. */
    @Query(
        "SELECT COALESCE(SUM(proteinG), 0) AS proteinG, COALESCE(SUM(carbG), 0) AS carbG, " +
            "COALESCE(SUM(fatG), 0) AS fatG, COALESCE(SUM(kcal), 0) AS kcal FROM block_log WHERE date = :date"
    )
    fun observeDayTotals(date: LocalDate): Flow<DayTotals>
}

/** A date's summed protein, carb and fat grams, and kcal. */
data class DayTotals(
    val proteinG: Double,
    val carbG: Double,
    val fatG: Double,
    val kcal: Double = 0.0,
)

/** A date's summed kcal. */
data class DateKcal(val date: LocalDate, val kcal: Double)

/** An entry with its food's names; both null for a button entry or a deleted food. */
data class BlockLogWithFood(
    @Embedded val entry: BlockLog,
    val foodName: String?,
    val foodNameHr: String?,
)
