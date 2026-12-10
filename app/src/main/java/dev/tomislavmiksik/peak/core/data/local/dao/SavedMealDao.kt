package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import dev.tomislavmiksik.peak.core.data.local.entity.MealWithItems
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMeal
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMealItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Dao
interface SavedMealDao {

    /** The meal and its items are saved together, or not at all; returns the meal's id. */
    @Transaction
    suspend fun insertMealWithItems(meal: SavedMeal, items: List<SavedMealItem>): Long {
        val mealId = insertMeal(meal)
        insertItems(items.map { it.copy(mealId = mealId) })
        return mealId
    }

    @Insert
    suspend fun insertMeal(meal: SavedMeal): Long

    @Insert
    suspend fun insertItems(items: List<SavedMealItem>)

    /** Deleting the meal deletes its items (CASCADE). */
    @Delete
    suspend fun delete(meal: SavedMeal)

    /**
     * Meals by name, each with its items ordered by position (a `@Relation` can't sort, so the
     * items are sorted here). Not a Room query itself: it wraps [observeMealsWithItemsRaw].
     */
    fun observeMealsWithItems(): Flow<List<MealWithItems>> =
        observeMealsWithItemsRaw().map { meals ->
            meals.map { it.copy(items = it.items.sortedBy { item -> item.position }) }
        }

    @Transaction
    @Query("SELECT * FROM saved_meal ORDER BY name")
    fun observeMealsWithItemsRaw(): Flow<List<MealWithItems>>
}
