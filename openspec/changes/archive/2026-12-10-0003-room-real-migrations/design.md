# Design: 0003 Room: real migrations instead of wiping data

## Screens and States

No screen changes.

## Navigation

No changes.

## Data and API

- Room database: file `peak_database` (was `phoenix_database`), version 4, schemas
  exported to `app/schemas/` and committed. No `fallbackToDestructiveMigration`.
- Migrations: `@AutoMigration(from = 3, to = 4)` on `PeakDatabase`. Hand-written
  `Migration` objects go in `core/data/local/Migrations.kt` for changes Room can't
  generate (renamed or split columns, changed types); `ALL_MIGRATIONS` stays as the list
  `DatabaseModule` and `MigrationTest` share, empty for now.
- DataStore: file `peak_preferences` (was `phoenix_preferences`).
- The old files stay on installs that had them and are not read.

## Technical Choices

- `@AutoMigration` for additive changes; it needs both schemas in `app/schemas/`, which is
  why they are committed.
- No destructive fallback, not even for versions 1 and 2: the renamed file can never be at
  those versions. A missing migration fails at startup instead of wiping data.
- `MigrationTest` keeps building version 3 from its exported schema (not
  `MigrationTestHelper`: room-testing needs a newer kotlinx.serialization than the app
  pins). Each future version adds a test in the same file.

## Risks

- A future schema change merged without a migration crashes the app at startup.
  `MigrationTest` only catches it if a test for that version is added; the task list for
  every schema change should include one.
