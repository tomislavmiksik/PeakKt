package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.Instant

/**
 * A saved meal: a name and an ordered list of items. Logging the meal copies each item into
 * the log unchanged (TOM-98).
 */
@Entity(tableName = "saved_meal")
data class SavedMeal(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val createdAt: Instant = Instant.now(),
)

/**
 * One item of a saved meal, like a [BlockLog]: a food with its grams, or a quick add of P/C/F
 * grams. The grams are kept even when there is a food, so logging the meal needs no food
 * lookup. Deleting the food removes the item (CASCADE); deleting the meal removes its items.
 */
@Entity(
    tableName = "saved_meal_item",
    foreignKeys = [
        ForeignKey(
            entity = SavedMeal::class,
            parentColumns = ["id"],
            childColumns = ["mealId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = Food::class,
            parentColumns = ["id"],
            childColumns = ["foodId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["mealId"]),
        Index(value = ["foodId"]),
    ],
)
data class SavedMealItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val mealId: Long,
    val position: Int,
    val foodId: Long? = null,
    val foodGrams: Double? = null,
    val proteinG: Double,
    val carbG: Double,
    val fatG: Double,
)

/** A meal with its items; [items] is ordered by [SavedMealItem.position]. */
data class MealWithItems(
    @Embedded val meal: SavedMeal,
    @Relation(entity = SavedMealItem::class, parentColumn = "id", entityColumn = "mealId")
    val items: List<SavedMealItem>,
)
