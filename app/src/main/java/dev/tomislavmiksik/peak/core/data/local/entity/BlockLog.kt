package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

/**
 * One logged entry: absolute macro grams and [kcal] for [date], whether logged from a [foodId]
 * with its [foodGrams] or as a quick add of blocks ([quickAdd]). Grams are stored, never block
 * counts, so changing the regimen doesn't rewrite history; blocks are grams / current block size,
 * computed for display only (TOM-98). [kcal] is the food's kcal for its grams, or for an entry
 * without a food 4 / 4 / 9 kcal per gram plus the hidden share (TOM-116).
 */
@Entity(
    tableName = "block_log",
    foreignKeys = [
        ForeignKey(
            entity = Food::class,
            parentColumns = ["id"],
            childColumns = ["foodId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["date"]),
        Index(value = ["foodId"]),
    ],
)
data class BlockLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val timestamp: Instant,
    val proteinG: Double,
    val carbG: Double,
    val fatG: Double,
    val foodId: Long? = null,
    val foodGrams: Double? = null,
    val quickAdd: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val kcal: Double = 0.0,
)
