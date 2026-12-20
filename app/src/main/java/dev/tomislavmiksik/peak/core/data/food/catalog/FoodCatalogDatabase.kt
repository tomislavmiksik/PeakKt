package dev.tomislavmiksik.peak.core.data.food.catalog

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * The built-in food catalogue (TOM-116), in its own file, `peak_food_catalog`, which backups leave
 * out (`backup_rules.xml`, `data_extraction_rules.xml`). It holds nothing the person made: it is
 * filled from the bundled or a downloaded food list, so a schema change may simply rebuild it.
 */
@Database(
    entities = [CatalogFood::class, CatalogFoodFts::class, CatalogMeta::class],
    version = 1,
    exportSchema = true,
)
abstract class FoodCatalogDatabase : RoomDatabase() {
    abstract fun catalogFoodDao(): CatalogFoodDao

    companion object {
        const val FILE_NAME = "peak_food_catalog"
    }
}
