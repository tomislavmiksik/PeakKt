package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.Meal
import kotlinx.coroutines.flow.Flow

/** The person's saved meals (TOM-117). Logging one is [NutritionRepository.logMeal]. */
interface SavedMealRepository {

    /** Every saved meal by name, in the phone's language. */
    val meals: Flow<List<Meal>>

    /**
     * Saves a new meal ([Meal.id] 0) or a changed one with its foods, all or nothing. Foods from the
     * catalogue are copied into Peak's own database.
     */
    suspend fun save(meal: Meal)

    /** Deletes the meal; what was logged from it stays. */
    suspend fun delete(mealId: Long)
}
