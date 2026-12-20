package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

/**
 * A barcode the person linked to a food when Open Food Facts didn't know it (change 0019). Kept
 * with their data (backed up); removed with the food.
 */
@Entity(
    tableName = "barcode_link",
    foreignKeys = [
        ForeignKey(
            entity = Food::class,
            parentColumns = ["id"],
            childColumns = ["foodId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("foodId")],
)
data class BarcodeLink(
    @PrimaryKey val barcode: String,
    val foodId: Long,
    val createdAt: Instant,
)
