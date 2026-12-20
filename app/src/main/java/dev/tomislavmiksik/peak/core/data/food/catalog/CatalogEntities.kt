package dev.tomislavmiksik.peak.core.data.food.catalog

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A built-in food in the catalogue database (TOM-116), values per 100 g. [fdcId] is USDA's ID and
 * the row ID, which the search table points at. [hidden] rows (older SR Legacy rows that
 * Foundation replaced) never show in search. [searchText] holds both names normalised
 * ([FoodSearchText]); [sortEn] and [sortHr] are the shown name normalised, for A–Z.
 */
@Entity(
    tableName = "catalog_food",
    indices = [
        Index(value = ["hidden", "isBrand", "sortEn"]),
        Index(value = ["hidden", "isBrand", "sortHr"]),
    ],
)
data class CatalogFood(
    @PrimaryKey val fdcId: Long,
    val name: String,
    val nameHr: String?,
    val category: String?,
    val dataType: String,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val isBrand: Boolean,
    val isFoundation: Boolean,
    val hidden: Boolean,
    val searchText: String,
    val sortEn: String,
    val sortHr: String,
)

/** Full-text index over [CatalogFood.searchText]; Room keeps it in step with triggers. */
@Fts4(contentEntity = CatalogFood::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "catalog_food_fts")
data class CatalogFoodFts(
    val searchText: String,
)

/** Which versions of the food list and of the Croatian names the catalogue was filled from. */
@Entity(tableName = "catalog_meta")
data class CatalogMeta(
    @PrimaryKey val id: Int = SINGLE_ROW,
    val foodsVersion: Int,
    val namesHrVersion: Int,
    /** The Open Food Facts products' version (change 0019); 0 for none. */
    val offVersion: Int = 0,
) {
    companion object {
        const val SINGLE_ROW = 1
    }
}
