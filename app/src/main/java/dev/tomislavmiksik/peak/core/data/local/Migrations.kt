package dev.tomislavmiksik.peak.core.data.local

import androidx.room.migration.Migration

/**
 * Hand-written migrations, in order, for schema changes Room can't generate from the exported
 * schemas in `app/schemas/` (renamed or split columns, changed types). Additive changes use
 * `@AutoMigration` on [PeakDatabase] instead. There is no destructive fallback: a version jump
 * without a migration fails at startup, so every schema change adds one and a test in
 * `MigrationTest` (TOM-97).
 */
val ALL_MIGRATIONS: Array<Migration> = emptyArray()
