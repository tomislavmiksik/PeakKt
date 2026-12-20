package dev.tomislavmiksik.peak.core.domain.model

import java.time.Instant

/** Where a food comes from; shown next to its name. */
enum class FoodOrigin { Usda, Custom }

/**
 * A food with its values per 100 g (TOM-116). [id] is the catalogue's ID (USDA's fdcId for built-in
 * foods). [nameHr] is the Croatian name, when the food has one; screens fall back to [name].
 */
data class FoodItem(
    val id: Long,
    val name: String,
    val nameHr: String?,
    val origin: FoodOrigin,
    val kcalPer100g: Double,
    val per100g: MacroGrams,
) {
    fun displayName(croatian: Boolean): String = if (croatian) nameHr ?: name else name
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
