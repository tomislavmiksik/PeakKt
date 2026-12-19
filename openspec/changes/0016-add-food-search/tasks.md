# Tasks: 0016 Add food: built-in USDA foods, search and grams

<!-- Starts once the decisions in proposal.md are taken. More than one review's worth by the
     kit's measure (stored data and a new screen, 12 new scenarios); kept as one change as
     Tomislav prefers fewer, bigger changes. Commits by part make it readable in order. -->

## 1. Data and logic

- [ ] 1.1 `tools/usda/`: `foods.csv` (fdcId, short English and Croatian names, category; about 200) for Tomislav's review, `build_foods.py`, `README.md` with the licence and citation; generate `app/src/main/assets/foods/usda-foods.json`
- [ ] 1.2 `Food`: `nameHr`, `searchText`, `category`; database version 8 with `AutoMigration(7, 8)`, schema `8.json`; `MigrationTest` 7 → 8
- [ ] 1.3 `FoodRepository` (domain) and `FoodRepositoryImpl` with `BuiltInFoodSeeder` (once per dataset version, upsert by fdcId, USDA only) and normalised search; unit tests for normalising ("Pileća" → "pileca"), ordering, seeding twice, and an instrumented `BuiltInFoodSeederTest`
- [ ] 1.4 `NutritionRepository.addFood`, removing and restoring a food entry, food entries in `NutritionDay`; food maths (grams → macros, main macro, shortcuts, kcal) in `core/domain`; unit tests with the scenarios' numbers (111 / 222 / 56 g, 266 kcal, 2 P, 0.6 F, ~290 kcal)
- [ ] 1.5 `AddFoodViewModel` (query, results, no results, error, selected food, grams, tracking mode, add); unit tests

## 2. Screens

- [ ] 2.1 `AddFoodScreen` (search field, list, no results, error, footer) with test IDs and previews; strings in `values` and `values-hr`
- [ ] 2.2 Selected food sheet (chip, stepper and field, shortcuts, preview, Add) for Blocks and Calories and macros, with test IDs and previews; screenshots to Tomislav before the flows
- [ ] 2.3 Navigation: `AddFoodRoute` from Nutrition today and Home, back with the "Added" snackbar and Undo; remove `PlaceholderKind.AddFood`
- [ ] 2.4 Logged today's food rows with Remove and Undo, in both modes; previews

## 3. Flows

- [ ] 3.1 `.maestro/food/search-offline.yaml`, `browse.yaml`, `search-croatian.yaml`, `no-results.yaml`
- [ ] 3.2 `.maestro/food/grams-stepper.yaml`, `block-shortcuts.yaml`, `grams-range.yaml`
- [ ] 3.3 `.maestro/food/add-to-today.yaml`, `add-undo.yaml`, `add-macros.yaml`, `remove-food.yaml`; each passes and fails without the change; the existing nutrition and home flows still pass

## 4. Changelog, checks and verification

- [ ] 4.1 Add a line to CHANGELOG.md under Unreleased (Added), for the people who use the app, ending with "(TOM-99, TOM-116)"
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` passes (JDK 21); `./gradlew --stop`
- [ ] 4.3 Verify on Android with the verify-change skill (`prodRelease` on emulator-5554 under the shared lock); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-19: Spec written; waiting for Tomislav's decisions 1 to 8 in proposal.md. Scenario "A food row can be removed and brought back" depends on decision 7 (B); "Croatian names and searching without accents" on decision 3 (A). If TOM-141/TOM-142 merge first, rebase and run flows with `APP_ID=dev.coralforge.peak`.
