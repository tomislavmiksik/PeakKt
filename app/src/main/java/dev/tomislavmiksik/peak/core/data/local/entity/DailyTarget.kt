package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One date's block target: the day type and its P/C/F block counts, with the block sizes they
 * were set with. Past dates never change when the regimen changes; today's row follows a
 * regimen saved today. Deleting a day type clears [dayTypeId] here (SET NULL); the blocks and
 * sizes stay (TOM-98).
 */
@Entity(
    tableName = "daily_target",
    foreignKeys = [
        ForeignKey(
            entity = DayType::class,
            parentColumns = ["id"],
            childColumns = ["dayTypeId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["dayTypeId"])],
)
data class DailyTarget(
    @PrimaryKey
    val date: LocalDate,
    val dayTypeId: String? = null,
    val proteinBlocks: Int,
    val carbBlocks: Int,
    val fatBlocks: Int,
    val proteinBlockGrams: Int,
    val carbBlockGrams: Int,
    val fatBlockGrams: Int,
    /**
     * The kcal the day type was saved with from the calculator (its `calcKcal`), the day's
     * target in Calories and macros; null when the blocks were set by hand (TOM-121).
     */
    val kcal: Int? = null,
)
