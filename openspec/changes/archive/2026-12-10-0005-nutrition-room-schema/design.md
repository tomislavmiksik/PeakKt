# Design: 0005 Nutrition: Room schema for foods, logs, saved meals and targets

No screens or navigation change. Decisions are in [proposal.md](proposal.md), behaviour in
the specs.

## Data and API

No API. Database `peak_database` goes from version 4 to 5 with
`@AutoMigration(from = 4, to = 5)`: every change is a new table. `app/schemas/…/5.json` is
committed. `regimen` and `day_type` don't change.

| Table | Columns | Keys and indices |
|---|---|---|
| `food` | `id` (auto), `name`, `kcalPer100g`, `proteinPer100g`, `carbPer100g`, `fatPer100g` (REAL), `source` (`USDA`/`OFF`/`CUSTOM`), `fdcId?`, `barcode?`, `isFavorite` | index `name`, `fdcId`, `barcode` |
| `block_log` | `id` (auto), `date` (epoch day), `timestamp` (epoch ms), `proteinG`, `carbG`, `fatG` (REAL), `foodId?`, `foodGrams?`, `quickAdd` | FK `foodId` → `food` ON DELETE SET NULL; index `date`, `foodId` |
| `saved_meal` | `id` (auto), `name`, `createdAt` | |
| `saved_meal_item` | `id` (auto), `mealId`, `position`, `foodId?`, `foodGrams?`, `proteinG`, `carbG`, `fatG` | FK `mealId` → `saved_meal` CASCADE; FK `foodId` → `food` CASCADE; index `mealId`, `foodId` |
| `week_schedule` | `dayOfWeek` (1 = Monday … 7, PK), `dayTypeId` | FK → `day_type` CASCADE; index `dayTypeId` |
| `daily_target` | `date` (PK, epoch day), `dayTypeId?`, `proteinBlocks`, `carbBlocks`, `fatBlocks`, `proteinBlockGrams`, `carbBlockGrams`, `fatBlockGrams` | FK `dayTypeId` → `day_type` SET NULL; index `dayTypeId` |

Foreign keys need `PRAGMA foreign_keys`; Room turns it on for databases with foreign keys.

`saved_meal_item` keeps a meal item's P/C/F grams even when it has a food, the same as
`block_log`, so logging a meal is a straight copy and needs no food lookup.

DAOs:

- `FoodDao`: upsert, delete, by id, observe favourites, search by name.
- `BlockLogDao`: insert, delete, observe entries for a date, observe `DayTotals(proteinG,
  carbG, fatG)` for a date (`COALESCE(SUM(…), 0)`, so an empty day is zeros, not null).
- `SavedMealDao`: insert a meal with its items in one transaction, observe meals with
  items (`@Relation`, ordered by `position`), delete.
- `WeekScheduleDao`: observe all, set a weekday, clear a weekday.
- `DailyTargetDao`: observe by date, `insertIfAbsent` (`OnConflictStrategy.IGNORE`), upsert.

`RegimenDao.save` gains the today rule: in the same transaction, if `daily_target` has a
row for today whose day type is one being saved, it is rewritten with the new blocks and
sizes. "Today" comes from the repository's injected `Clock`, so tests can fix it.

`BlockCalculator.toBlocks(grams, blockGrams): Double?` returns null when `blockGrams <= 0`.

## Technical Choices

- `Double` for grams, not `Int`: a food's grams per 100 g times the portion is rarely
  whole, and rounding at storage would drift the day's totals.
- No hand-written migration: Room generates the 4 → 5 one from the exported schemas,
  as TOM-97 set up. `MigrationTest`'s helper is generalised to build any exported version.

## Risks

- A wrong foreign key action loses history silently. `NutritionDaoTest` covers the
  delete cases.
- `day_type` must keep being saved with `@Upsert` (an UPDATE on conflict), never
  `OnConflictStrategy.REPLACE`: REPLACE deletes the row first, which would fire the
  CASCADE and wipe the week schedule each time the regimen is saved. `NutritionDaoTest`
  saves the regimen and checks the schedule is still there.
