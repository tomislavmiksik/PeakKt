# Tasks: 0016 Add food: USDA foods, search, grams and stored kcal

<!-- More than one review's worth by the kit's measure (stored data, kcal and a new screen);
     kept as one change as Tomislav prefers fewer, bigger changes, with the barcode, Open Food
     Facts and the offline state in change 0019. Commits by part make it readable in order. -->

## 1. Data and logic

- [x] 1.1 `tools/usda/build_foods.py` and `README.md` (licence, citation, how to rebuild); generate `app/src/main/assets/foods/usda-foods.json` (8,202 foods, SR Legacy 2018-04 and Foundation 2026-10-29, version 1)
- [x] 1.2 `tools/usda/names-hr.csv` with Croatian drafts for the 409 Foundation foods; `app/src/main/assets/foods/usda-foods-hr.json`
- [x] 1.3 Libraries: `androidx.paging` runtime and Compose, `room-paging`; check the merged manifest adds nothing
- [x] 1.4 `peak_database` version 9: `BlockLog.kcal`, `Food.nameHr`; `AutoMigration(8, 9)` with the kcal backfill; schema `9.json`; `MigrationTest` 8 → 9
- [x] 1.5 `FoodCatalogDatabase` (`peak_food_catalog`: foods, FTS4, meta), excluded in `backup_rules.xml` and `data_extraction_rules.xml`; `FoodCatalogSeeder` (streaming, versions, mutex); unit tests for normalising and the FTS query; instrumented `FoodCatalogSeederTest`
- [x] 1.6 `FoodCatalogUpdater` behind `BuildConfig.FOOD_CATALOG_URL` (empty: off); unit test `FoodCatalogUpdaterTest` with a fake
- [x] 1.7 `FoodRepository` with a paged search (ranking, hidden rows, display language)
- [x] 1.8 kcal: button entries store 4 / 4 / 9 plus the hidden share, `DayTotals.kcal`, `NutritionDay` eaten kcal; Nutrition today and Home read stored kcal; the target stays `BlockCalculator.totalKcal`; unit tests with the scenarios' numbers
- [x] 1.9 `NutritionRepository.addFood` (copies the catalogue food into `food`), remove and restore an entry, food entries in `NutritionDay`; food maths in `core/domain` with unit tests (111 / 222 / 56 g, 249 and 123 kcal, 2 P, 0.4 F)
- [x] 1.10 `AddFoodViewModel`; unit tests

## 2. Screens

- [x] 2.1 `AddFoodScreen` (search field, paged list, no results, error, footer) with test IDs and previews; strings in `values` and `values-hr`
- [x] 2.2 Selected food sheet for Blocks and for Calories and macros (F8 A), with test IDs and previews
- [x] 2.3 Navigation: `AddFoodRoute` from Nutrition today and Home, back with the "Added" snackbar and Undo; remove `PlaceholderKind.AddFood`
- [x] 2.4 Logged today's food rows with the Remove icon button and Undo; kcal lines without "~"; previews

## 3. Flows

- [x] 3.1 `.maestro/food/search-offline.yaml`, `browse.yaml`, `search-croatian.yaml`, `search-words.yaml`, `no-results.yaml`
- [x] 3.2 `.maestro/food/grams-stepper.yaml`, `block-shortcuts.yaml`, `grams-range.yaml`
- [x] 3.3 `.maestro/food/add-to-today.yaml`, `add-undo.yaml`, `add-macros.yaml`, `remove-food.yaml`
- [x] 3.4 Update the kcal values in the existing flows the modified scenarios name, in a commit that says why; every flow passes

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md under Unreleased: Added (foods, Add food, TOM-99, TOM-116), Changed (kcal counted from what was logged, TOM-116)
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` passes (JDK 21); `./gradlew --stop`
- [x] 4.3 Verify on Android with the verify-change skill (`prodRelease`, `APP_ID=dev.coralforge.peak`, emulator-5554 under the shared lock); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-19: First draft (200 foods) revised after Tomislav's answers: full SR Legacy and Foundation data, Croatian names linked by `fdcId`, Paging 3, stored kcal, no meals, Remove icon button, F1 (Cloudflare file behind a per-flavour URL), F6 (change 0019), F8 A. F9 and F10 built with the recommendation. Rebased on origin/main 7c58605 (app ID `dev.coralforge.peak`).
- 2026-12-19: USDA downloads used: `FoodData_Central_sr_legacy_food_json_2018-04.zip` (13.5 MB) and `FoodData_Central_foundation_food_json_2026-10-29.zip` (0.7 MB) from https://fdc.nal.usda.gov/download-datasets, kept outside the repo.
- 2026-12-20: Built. Merged manifest: Paging and room-paging add nothing (no permission, no
  component). The Home snackbar of design.md isn't built: adding from Home returns to Home
  without "Added" (Nutrition today shows it when opened from there); the food is in Logged
  today either way. `FoodPagingTest` became part of the instrumented `FoodCatalogSeederTest`
  (pages through all 8,000 visible foods on SQLite); the JVM `FoodCatalogSeederJvmTest`
  parses the bundled file. 198 unit tests, detekt and lint pass.
- Croatian names for the 7,793 SR Legacy foods: drafted in batches after this change (they fall back to English meanwhile); Tomislav reviews `names-hr.csv`.
- 2026-12-20: Verified on Android: 72/72 flows (suite 71/72; the Add food placeholder flow and a
  scroll in search-croatian were fixed in flow commits and rerun, 3/3) and the instrumented tests
  20/20. Report: `.agents/runs/0016-report/report.md` (not committed).
