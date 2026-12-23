package dev.tomislavmiksik.peak.core.data.food

import dev.tomislavmiksik.peak.core.data.local.dao.FoodDao
import dev.tomislavmiksik.peak.core.data.local.entity.Food
import dev.tomislavmiksik.peak.core.data.local.entity.FoodSource
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin

/**
 * The food's ID in Peak's own database, copying a catalogue food the first time it is logged or saved
 * in a meal.
 */
internal suspend fun FoodDao.localIdOf(food: FoodItem): Long {
    if (food.origin == FoodOrigin.Custom) return food.id
    val existing = when (food.origin) {
        // An Open Food Facts product is known by its barcode (change 0019).
        FoodOrigin.OpenFoodFacts -> food.barcode?.let { findByBarcode(it) }
        else -> findBySourceId(FoodSource.USDA, food.id.toString())
    }
    return existing?.id ?: insert(food.toLocalFood())
}

private fun FoodItem.toLocalFood(): Food {
    val off = origin == FoodOrigin.OpenFoodFacts
    return Food(
        name = name,
        nameHr = nameHr,
        kcalPer100g = kcalPer100g,
        proteinPer100g = per100g.protein,
        carbPer100g = per100g.carb,
        fatPer100g = per100g.fat,
        source = if (off) FoodSource.OFF else FoodSource.USDA,
        fdcId = if (off) null else id.toString(),
        barcode = barcode,
    )
}
