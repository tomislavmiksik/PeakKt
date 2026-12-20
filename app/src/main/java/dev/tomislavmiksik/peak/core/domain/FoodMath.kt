package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import kotlin.math.roundToInt

/** Grams of a food as kcal, macros and blocks (TOM-116). Values are per 100 g. */
object FoodMath {

    const val MIN_GRAMS = 1
    const val MAX_GRAMS = 2000
    const val STEP_GRAMS = 10
    const val DEFAULT_GRAMS = 100

    private const val PER = 100.0

    /** Below this many blocks per 100 g a food has no main macro (water, black coffee). */
    private const val MIN_BLOCKS_PER_100G = 0.05

    /** The block shortcuts, as multiples of one block of the main macro. */
    val SHORTCUT_BLOCKS = listOf(0.5, 1.0, 2.0)

    fun kcal(food: FoodItem, grams: Double): Double = food.kcalPer100g * grams / PER

    fun macros(food: FoodItem, grams: Double): MacroGrams = MacroGrams(
        protein = food.per100g.protein * grams / PER,
        carb = food.per100g.carb * grams / PER,
        fat = food.per100g.fat * grams / PER,
    )

    /** The macro with the most blocks per 100 g at [sizes]; null for a food with almost none. */
    fun mainMacro(food: FoodItem, sizes: BlockSizes): Macro? = Macro.entries
        .map { macro -> macro to blocksPer100g(food, macro, sizes) }
        .filter { (_, blocks) -> blocks >= MIN_BLOCKS_PER_100G }
        .maxByOrNull { (_, blocks) -> blocks }
        ?.first

    /** Whole grams of the food that hold [blocks] blocks of [macro] ("1 P = 111 g"). */
    fun gramsFor(food: FoodItem, macro: Macro, blocks: Double, sizes: BlockSizes): Int? {
        val perGram = food.per100g[macro] / PER
        if (perGram <= 0.0) return null
        return (blocks * sizes.gramsOf(macro) / perGram).roundToInt()
    }

    fun isValid(grams: Int?): Boolean = grams != null && grams in MIN_GRAMS..MAX_GRAMS

    private fun blocksPer100g(food: FoodItem, macro: Macro, sizes: BlockSizes): Double {
        val size = sizes.gramsOf(macro)
        return if (size <= 0) 0.0 else food.per100g[macro] / size
    }

    private fun BlockSizes.gramsOf(macro: Macro): Int = when (macro) {
        Macro.Protein -> proteinGrams
        Macro.Carb -> carbGrams
        Macro.Fat -> fatGrams
    }
}
