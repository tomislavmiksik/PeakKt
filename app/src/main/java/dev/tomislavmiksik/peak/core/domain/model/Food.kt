package dev.tomislavmiksik.peak.core.domain.model

import java.time.Instant

/** Where a food comes from; shown next to its name. */
enum class FoodOrigin { Usda, OpenFoodFacts, Custom }

/** Which sources search shows (change 0019's chips). */
enum class FoodSourceFilter { All, Usda, OpenFoodFacts }

/** What a barcode lookup found (change 0019). */
sealed interface BarcodeResult {
    data class Found(val food: FoodItem) : BarcodeResult

    /** Neither the phone nor Open Food Facts knows [code]. */
    data class NotFound(val code: String) : BarcodeResult

    /** Open Food Facts couldn't be reached; not the same as not found. */
    data class Unreachable(val code: String) : BarcodeResult
}

/** Open Food Facts' online search (change 0019). */
sealed interface OnlineFoods {
    data class Found(val foods: List<FoodItem>) : OnlineFoods
    data object Unreachable : OnlineFoods
}

/**
 * A food with its values per 100 g (TOM-116). [id] is the catalogue's ID (USDA's fdcId for built-in
 * foods; for Open Food Facts products [barcode] identifies them, change 0019). [nameHr] is the
 * Croatian name, when the food has one; screens fall back to [name].
 */
data class FoodItem(
    val id: Long,
    val name: String,
    val nameHr: String?,
    val origin: FoodOrigin,
    val kcalPer100g: Double,
    val per100g: MacroGrams,
    /** The product's barcode (Open Food Facts), when known. */
    val barcode: String? = null,
    val brand: String? = null,
    /** The product's photo (Open Food Facts, change 0024), when an online answer carried it. */
    val imageUrl: String? = null,
) {
    fun displayName(croatian: Boolean): String = if (croatian) nameHr ?: name else name

    /** A key unique across sources, for lists. */
    val key: String get() = barcode?.let { "off-$it" } ?: "${origin.name}-$id"
}

/** A food logged on a day: its exact grams, kcal and macro grams, and when it was logged. */
data class LoggedFood(
    val entryId: Long,
    val name: String,
    val nameHr: String?,
    val grams: Double,
    val kcal: Double,
    val macros: MacroGrams,
    val at: Instant,
) {
    fun displayName(croatian: Boolean): String = if (croatian) nameHr ?: name else name
}

/**
 * What Undo needs to take back an added food, or to bring back a removed one with the same values
 * ([foodId] is the food's ID in Peak's own database).
 */
data class FoodLogUndo(
    val entryId: Long,
    val date: java.time.LocalDate,
    val foodId: Long?,
    val name: String,
    val nameHr: String?,
    val grams: Double,
    val kcal: Double,
    val macros: MacroGrams,
    val at: Instant,
) {
    fun displayName(croatian: Boolean): String = if (croatian) nameHr ?: name else name
}
