package dev.tomislavmiksik.peak.core.data.meals

import dev.tomislavmiksik.peak.core.data.food.localIdOf
import dev.tomislavmiksik.peak.core.data.food.toFoodItem
import dev.tomislavmiksik.peak.core.data.local.Transactor
import dev.tomislavmiksik.peak.core.data.local.dao.FoodDao
import dev.tomislavmiksik.peak.core.data.local.dao.SavedMealDao
import dev.tomislavmiksik.peak.core.data.local.entity.MealWithItems
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMeal
import dev.tomislavmiksik.peak.core.data.local.entity.SavedMealItem
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.core.domain.repository.SavedMealRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.Collator
import java.time.Clock
import javax.inject.Inject

class SavedMealRepositoryImpl @Inject constructor(
    private val savedMealDao: SavedMealDao,
    private val foodDao: FoodDao,
    private val transactor: Transactor,
    private val clock: Clock,
) : SavedMealRepository {

    override val meals: Flow<List<Meal>> = savedMealDao.observeMealsWithItems().map { rows ->
        val byName = Collator.getInstance()
        rows.map { it.toMeal() }.sortedWith { a, b -> byName.compare(a.name, b.name) }
    }

    override suspend fun save(meal: Meal) {
        transactor.transaction {
            val items = meal.items.mapIndexed { index, item ->
                SavedMealItem(
                    mealId = meal.id,
                    position = index,
                    foodId = foodDao.localIdOf(item.food),
                    foodGrams = item.grams,
                    proteinG = item.macros.protein,
                    carbG = item.macros.carb,
                    fatG = item.macros.fat,
                    kcal = item.kcal,
                )
            }
            val existing = meal.id.takeIf { it != 0L }?.let { savedMealDao.getMeal(it) }
            val row = SavedMeal(
                id = existing?.id ?: 0,
                name = meal.name,
                createdAt = existing?.createdAt ?: clock.instant(),
                slot = meal.slot,
                onTraining = meal.onTraining,
                onRest = meal.onRest,
            )
            if (existing == null) {
                savedMealDao.insertMealWithItems(row, items)
            } else {
                savedMealDao.updateMealWithItems(row, items)
            }
        }
    }

    override suspend fun delete(mealId: Long) = savedMealDao.deleteById(mealId)
}

/** The editor makes only food items, so an item without a food isn't read (design of 0042). */
private fun MealWithItems.toMeal() = Meal(
    id = meal.id,
    name = meal.name,
    slot = meal.slot,
    onTraining = meal.onTraining,
    onRest = meal.onRest,
    items = items.mapNotNull { (item, food) ->
        food?.let {
            MealItem(
                food = it.toFoodItem(),
                grams = item.foodGrams ?: 0.0,
                kcal = item.kcal,
                macros = MacroGrams(item.proteinG, item.carbG, item.fatG),
            )
        }
    },
)
