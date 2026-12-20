package dev.tomislavmiksik.peak.core.data.food.catalog

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The food list files (TOM-116), as `tools/usda/build_foods.py` writes them: a manifest with each
 * file's version and path, the foods keyed by fdcId, and the Croatian names keyed by fdcId. The
 * bundled copies are in `assets/foods/`; newer ones may be downloaded (see [FoodCatalogUpdater]).
 */
@Serializable
data class FoodListManifest(
    val foods: FoodListFile,
    val namesHr: FoodListFile,
)

@Serializable
data class FoodListFile(
    val version: Int,
    val path: String,
)

@Serializable
data class FoodListDocument(
    val version: Int,
    val foods: Map<String, FoodRecord>,
)

/** One USDA food, values per 100 g. */
@Serializable
data class FoodRecord(
    val fdcId: Long,
    val dataType: String,
    val name: String,
    val category: String? = null,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val brand: Boolean = false,
    val replacedBy: Long? = null,
)

@Serializable
data class FoodNamesDocument(
    val version: Int,
    val names: Map<String, String>,
)

internal val FoodListJson = Json { ignoreUnknownKeys = true }
