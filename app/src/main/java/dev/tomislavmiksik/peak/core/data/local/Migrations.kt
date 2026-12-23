package dev.tomislavmiksik.peak.core.data.local

import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.tomislavmiksik.peak.core.domain.BlockCalculator

/**
 * Hand-written migrations, in order, for schema changes Room can't generate from the exported
 * schemas in `app/schemas/` (renamed or split columns, changed types). Additive changes use
 * `@AutoMigration` on [PeakDatabase] instead. There is no destructive fallback: a version jump
 * without a migration fails at startup, so every schema change adds one and a test in
 * `MigrationTest` (TOM-97).
 */
val ALL_MIGRATIONS: Array<Migration> = emptyArray()

/**
 * Version 8 to 9 adds `block_log.kcal` (TOM-116). Room adds the column with 0; this fills it for
 * the entries already logged: from the food's kcal when the entry has one, else 4 / 4 / 9 kcal per
 * gram plus the hidden share, as new button entries store it.
 */
class Migration8To9 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        // As BlockCalculator.entryKcal: in whole percent, so 100 kcal is exactly 115.
        val percent = (100 + BlockCalculator.HIDDEN_MACRO_SHARE * 100).toInt()
        db.execSQL(
            "UPDATE block_log SET kcal = (proteinG * 4 + carbG * 4 + fatG * 9) * $percent / 100.0",
        )
        db.execSQL(
            "UPDATE block_log SET kcal = (SELECT food.kcalPer100g * block_log.foodGrams / 100.0 " +
                "FROM food WHERE food.id = block_log.foodId) " +
                "WHERE foodId IS NOT NULL AND foodGrams IS NOT NULL",
        )
    }
}

/**
 * Version 12 to 13 adds `saved_meal_item.kcal` (TOM-117). Room adds the column with 0; this fills it
 * from each item's food.
 */
class Migration12To13 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "UPDATE saved_meal_item SET kcal = (SELECT food.kcalPer100g * saved_meal_item.foodGrams / 100.0 " +
                "FROM food WHERE food.id = saved_meal_item.foodId) " +
                "WHERE foodId IS NOT NULL AND foodGrams IS NOT NULL",
        )
    }
}
