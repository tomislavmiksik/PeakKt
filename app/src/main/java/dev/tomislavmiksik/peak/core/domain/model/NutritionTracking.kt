package dev.tomislavmiksik.peak.core.domain.model

/**
 * How Peak shows nutrition (TOM-137): as blocks, or as grams and kcal. Only the display changes;
 * logs are grams either way.
 */
enum class NutritionTracking { Blocks, Macros }
