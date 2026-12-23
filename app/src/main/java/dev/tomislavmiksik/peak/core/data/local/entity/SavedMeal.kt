package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.Instant

/**
 * A saved meal: a name, when it's eaten ([slot], the person's own words) and the day types it's for,
 * and an ordered list of items. Logging the meal copies each item into the log unchanged (TOM-98,
 * TOM-117).
 */
@Entity(tableName = "saved_meal")
data class SavedMeal(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val createdAt: Instant = Instant.now(),
    val slot: String? = null,
    @ColumnInfo(defaultValue = "1")
    val onTraining: Boolean = true,
    @ColumnInfo(defaultValue = "1")
    val onRest: Boolean = true,
)

/**
 * One item of a saved meal, like a [BlockLog]: a food with its grams, or a quick add of P/C/F
 * grams. The grams and [kcal] are kept even when there is a food, so a later change of the food
 * leaves the meal alone. Deleting the food removes the item (CASCADE); deleting the meal removes its items.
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
    @ColumnInfo(defaultValue = "0")
    val kcal: Double = 0.0,
)

/** An item with its food; null for a quick add. */
data class SavedMealItemWithFood(
    @Embedded val item: SavedMealItem,
    @Relation(parentColumn = "foodId", entityColumn = "id")
    val food: Food?,
)

/** A meal with its items; [items] is ordered by [SavedMealItem.position]. */
data class MealWithItems(
    @Embedded val meal: SavedMeal,
    @Relation(entity = SavedMealItem::class, parentColumn = "id", entityColumn = "mealId")
    val items: List<SavedMealItemWithFood>,
)
