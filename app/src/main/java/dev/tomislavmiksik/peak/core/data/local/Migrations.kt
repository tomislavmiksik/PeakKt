package dev.tomislavmiksik.peak.core.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 3 → 4: block sizes and day types for the block calculator (TOM-111). Only adds tables, so the
 * user, measurements and progress photos stored at version 3 stay. SQL from
 * `app/schemas/…PeakDatabase/4.json`.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `regimen` (
                `id` INTEGER NOT NULL,
                `proteinBlockGrams` INTEGER NOT NULL,
                `carbBlockGrams` INTEGER NOT NULL,
                `fatBlockGrams` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `day_type` (
                `id` TEXT NOT NULL,
                `name` TEXT,
                `proteinBlocks` INTEGER NOT NULL,
                `carbBlocks` INTEGER NOT NULL,
                `fatBlocks` INTEGER NOT NULL,
                `calcKcal` INTEGER,
                `calcProteinGrams` INTEGER,
                `calcCarbShare` INTEGER,
                `sortOrder` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

/** Every real migration, in order. Version jumps without one still wipe the database (TOM-97). */
val ALL_MIGRATIONS = arrayOf(MIGRATION_3_4)
