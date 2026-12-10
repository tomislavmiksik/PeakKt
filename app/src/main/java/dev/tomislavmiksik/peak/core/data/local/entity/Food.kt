package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A food with its macros per 100 g, metric. [source] tells where it came from; [fdcId] and
 * [barcode] are indexed for lookup, not unique. Deleting a food keeps logged entries (their
 * link is cleared, grams stay) and removes it from saved meals (TOM-98).
 */
@Entity(
    tableName = "food",
    indices = [
        Index(value = ["name"]),
        Index(value = ["fdcId"]),
        Index(value = ["barcode"]),
    ],
)
data class Food(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val carbPer100g: Double,
    val fatPer100g: Double,
    val source: FoodSource,
    val fdcId: String? = null,
    val barcode: String? = null,
    val isFavorite: Boolean = false,
)

enum class FoodSource { USDA, OFF, CUSTOM }
