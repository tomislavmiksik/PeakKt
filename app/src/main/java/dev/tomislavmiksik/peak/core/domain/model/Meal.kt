package dev.tomislavmiksik.peak.core.domain.model

import dev.tomislavmiksik.peak.core.domain.FoodMath

/**
 * A saved meal (TOM-117). [slot] is when it's eaten, in the person's own words ("Breakfast", "16:30").
 * A meal for neither day type shows only among all meals. [id] is 0 until it's saved.
 */
data class Meal(
    val id: Long = 0,
    val name: String,
    val slot: String? = null,
    val onTraining: Boolean = true,
    val onRest: Boolean = true,
    val items: List<MealItem> = emptyList(),
) {
    val kcal: Double get() = items.sumOf { it.kcal }
    val macros: MacroGrams get() = items.map { it.macros }.sum()
}

/**
 * A food in a meal with the [kcal] and [macros] of its [grams]. They're kept as they were saved, so a
 * later change of the food leaves the meal alone; [withGrams] works them out from the food again.
 */
data class MealItem(
    val food: FoodItem,
    val grams: Double,
    val kcal: Double,
    val macros: MacroGrams,
) {
    fun withGrams(grams: Double): MealItem = of(food, grams)

    companion object {
        fun of(food: FoodItem, grams: Double) =
            MealItem(food, grams, FoodMath.kcal(food, grams), FoodMath.macros(food, grams))
    }
}

/** What a logged meal's snackbar shows, with the day's block [sizes], and the entries its Undo removes. */
data class MealLogUndo(
    val entryIds: List<Long>,
    val name: String,
    val kcal: Double,
    val macros: MacroGrams,
    val sizes: BlockSizes,
)

fun List<MacroGrams>.sum() = MacroGrams(
    protein = sumOf { it.protein },
    carb = sumOf { it.carb },
    fat = sumOf { it.fat },
)
