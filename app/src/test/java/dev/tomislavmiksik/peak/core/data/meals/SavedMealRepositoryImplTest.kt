package dev.tomislavmiksik.peak.core.data.meals

import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.testing.FakeNutritionDb
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Saved meals over the in-memory tables (TOM-117). */
class SavedMealRepositoryImplTest {

    private val db = FakeNutritionDb()
    private val clock = MutableClock(Instant.parse("2026-12-07T12:00:00Z"))
    private val repository = SavedMealRepositoryImpl(db.savedMealDao, db.foodDao, db.transactor, clock)

    private val chicken = FoodItem(
        id = 2646170,
        name = "Chicken, breast, boneless, skinless, raw",
        nameHr = "Pileća prsa, bez kosti i kože, sirova",
        origin = FoodOrigin.Usda,
        kcalPer100g = 112.0,
        per100g = MacroGrams(protein = 22.5, carb = 0.0, fat = 1.93),
    )
    private val banana = chicken.copy(id = 1105314, name = "Bananas", nameHr = null, kcalPer100g = 97.0)

    private suspend fun meals() = repository.meals.first()

    @Test
    fun `a meal is read back with its foods in order, copied once into Peak's own database`() = runTest {
        val items = listOf(MealItem.of(chicken, 200.0), MealItem.of(banana, 100.0), MealItem.of(chicken, 50.0))
        repository.save(Meal(name = "Lunch", slot = "Noon", onRest = false, items = items))

        assertEquals(Meal(1, "Lunch", "Noon", onTraining = true, onRest = false, items = items), meals().single())
        assertEquals(377.0, meals().single().kcal, 1e-9)
        assertEquals(2, db.foods.value.size)
    }

    @Test
    fun `saving a changed meal replaces its foods and keeps when it was made`() = runTest {
        repository.save(Meal(name = "Lunch", items = listOf(MealItem.of(chicken, 200.0), MealItem.of(banana, 100.0))))
        val created = db.meals.value.single().createdAt
        clock.now = clock.now.plusSeconds(60)

        val meal = meals().single()
        repository.save(meal.copy(name = "Dinner", items = listOf(meal.items.first().withGrams(100.0))))

        val changed = meals().single()
        assertEquals("Dinner", changed.name)
        assertEquals(112.0, changed.kcal, 1e-9)
        assertEquals(1, db.mealItems.value.size)
        assertEquals(created, db.meals.value.single().createdAt)
    }

    @Test
    fun `a food whose values change later leaves the meal alone, until its grams change`() = runTest {
        repository.save(Meal(name = "Lunch", items = listOf(MealItem.of(chicken, 200.0))))
        db.foodDao.upsert(db.foods.value.single().copy(kcalPer100g = 150.0))

        repository.save(meals().single().copy(name = "Renamed"))
        assertEquals(224.0, meals().single().kcal, 1e-9)

        val meal = meals().single()
        repository.save(meal.copy(items = meal.items.map { it.withGrams(100.0) }))
        assertEquals(150.0, meals().single().kcal, 1e-9)
    }

    @Test
    fun `a deleted food leaves its meals`() = runTest {
        repository.save(Meal(name = "Lunch", items = listOf(MealItem.of(chicken, 200.0), MealItem.of(banana, 100.0))))
        db.foodDao.delete(db.foods.value.first())
        assertEquals(listOf("Bananas"), meals().single().items.map { it.food.name })
    }

    @Test
    fun `meals are by name whatever the case, and Delete removes one with its foods`() = runTest {
        listOf("skyr", "Banana", "Shake").forEach {
            repository.save(Meal(name = it, items = listOf(MealItem.of(chicken, 1.0))))
        }
        assertEquals(listOf("Banana", "Shake", "skyr"), meals().map { it.name })

        meals().forEach { repository.delete(it.id) }
        assertTrue(meals().isEmpty())
        assertTrue(db.mealItems.value.isEmpty())
    }
}
