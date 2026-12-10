# Ticket

Source: https://linear.app/tomislav/issue/TOM-98/nutrition-room-entities-and-daos-food-blocklog-savedmeal-daytype

## Nutrition: Room entities and DAOs (Food, BlockLog, SavedMeal, DayType)

Schema for the block system. All values are stored in metric units, like the rest of Peak.

* `Food`: `id`, `name`, `kcal/protein/carbs/fat` per 100 g, `source` (USDA / OFF / CUSTOM), `fdcId?`, `barcode?`, `isFavorite`
* `BlockLog`: `id`, `date`, `timestamp`, `proteinG`, `carbG`, `fatG` (absolute grams), `foodId?`, `foodGrams?`, `quickAdd` (true if logged directly as blocks, without a food)
* `SavedMeal` + `SavedMealItem`: preset meals with blocks or grams per food

**Blocks are custom (see TOM-105).** Default is P = 25 g, C = 30 g, F = 10 g, but the user can change block size and targets.

> [!IMPORTANT]
> `BlockLog` stores **absolute macro grams** (`proteinG`, `carbG`, `fatG`) at the time of logging, not a block count. Blocks are computed only for display (grams / current block size). That way changing the regimen doesn't rewrite history.

* `DayTarget` → `DayType`: the user defines day types (Training, Rest, Refeed…) with block targets, plus `WeekSchedule` (day of week → `DayType`)
* `BlockSize`: grams per block for P/C/F (one active row, or DataStore)
* `DailyTargetSnapshot`: target stored per date, so changing the regimen doesn't rewrite past days

**Tasks:**

- [ ] Entities and enums
- [ ] DAOs with `Flow` queries for today's total
- [ ] Migration to the new database version
- [ ] Unit tests for grams-per-block calculation

## Comment (Tomislav Mikšik, 2026-12-09)

TOM-111 already added two Room tables, `regimen` (block sizes, default 25/30/10 g) and `day_type` (training and rest, with block counts and the calculator inputs), with a database migration from version 3 to 4. Extend these tables rather than creating new ones, and add the next migration from version 4.
