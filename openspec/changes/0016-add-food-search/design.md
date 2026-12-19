# Design: 0016 Add food: built-in USDA foods, search and grams

Behaviour and decisions are in [proposal.md](proposal.md) and the specs; this file covers
how it is built. Sections that depend on an open decision say which.

## Screens and States

**Add food** (`ui/food/AddFoodScreen.kt`, `AddFoodViewModel`), canvas "Add food",
"Add food · Search and sources", "Add food · Results", "Search · no results":

- Top bar with Back and "Add food"; the search field below it (focused on open, keyboard
  shown); the list; the footer "Data: USDA FoodData Central" at the end of the list.
- States: `Loading` (first read only; normally one frame, no skeleton), `Results(query,
  foods)`, `NoResults(query)`, `Error` (database read failed: message and Retry; never an
  empty list). Empty query → all foods A–Z.
- Each row: name (app language), "120 kcal · 23 g P · 0 g C · 3 g F per 100 g", and in
  Blocks the chip "1 P = 111 g". Rows are at least the touch target high; no fixed sizes.
- Test IDs: `food-search`, `food-list`, `food-row-<fdcId>`, `food-row-<fdcId>-name`,
  `food-row-<fdcId>-macros`, `food-row-<fdcId>-chip`, `food-no-results`,
  `food-no-results-title`, `food-error`, `food-retry`, `food-attribution`.

**Selected food sheet** (`ModalBottomSheet`, canvas "Selected food", sheet layout):

- Name, "USDA · per 100 g: 120 kcal · 23 g P · 0 g C · 3 g F", chip "1 P = 111 g" (Blocks
  only), − / grams field / +, shortcuts (Blocks only), preview ("222 g is 266 kcal", then
  Protein, Carbs, Fat each "50 g · 2 P", blocks left out in Calories and macros), the note
  about exact grams, and "Add to today" (decision 5) full width.
- Field: numeric keyboard, whole grams; out of range → supporting text "1 to 2000 g" in the
  error colour and Add disabled.
- `testTagsAsResourceId = true` inside the sheet. Test IDs: `food-sheet`,
  `food-sheet-name`, `food-sheet-chip`, `food-grams`, `food-grams-minus`, `food-grams-plus`,
  `food-shortcut-half`, `food-shortcut-one`, `food-shortcut-two`, `food-preview-kcal`,
  `food-preview-protein`, `food-preview-carb`, `food-preview-fat`, `food-add`.

**Nutrition today, Logged today**: a row per food entry (`nutrition-logged-food-<entryId>`,
with `-name`, `-grams`, `-amount`, `-remove`), sorted by time with the existing
`nutrition-logged-buttons` row. Snackbars "Added: …" and "Removed: …" with Undo, through the
existing snackbar host.

Previews for every state of both composables (results, no results, error, Blocks and
Calories and macros sheet, out of range), `@PreviewLightDark` and `@PreviewFontScale`.

## Navigation

- A new `AddFoodRoute` replaces `PlaceholderRoute(PlaceholderKind.AddFood)` from Nutrition
  today and Home (`MainScreen.kt`); `PlaceholderKind.AddFood` and its string go.
- Add pops back to where Add food was opened and hands the added entry to Nutrition today
  for the snackbar (via the back stack entry's saved state, or a shared one-shot event in
  `NutritionRepository`). Opened from Home, Add returns to Home and its snackbar shows there.
- System Back and predictive back work normally (no interception): Back closes the sheet,
  then the screen.

## Data and API

- No network. `FoodRepository` (domain interface) with `search(query): Flow<List<Food>>`
  and `get(id)`. The implementation reads Room only. TOM-106 later adds a remote source
  behind the same interface (local first, then remote, results cached into `food`), so the
  screen doesn't change.
- `food` gains nullable `nameHr`, `searchText` (lower case, accents stripped, both names)
  and `category`, database version 8 by `AutoMigration(7, 8)`; schema `8.json` exported;
  `MigrationTest` gains 7 → 8. Search: `WHERE searchText LIKE '%' || :q || '%'` with
  `:q` normalised the same way, ordered by "starts with" then name.
- Seed (decision 1, option A): `assets/foods/usda-foods.json` (`datasetVersion`, foods with
  `fdcId`, `name`, `nameHr`, `category`, kcal/P/C/F per 100 g). `BuiltInFoodSeeder` runs
  once per dataset version, under a mutex, before the first search: it upserts by `fdcId`
  with `source = USDA` (never touching `CUSTOM` foods or log entries) and stores the
  version in DataStore (`food_dataset_version`). After `clearState` the version is gone
  too, so it seeds again.
- Adding: `NutritionRepository.addFood(date, food, grams)` inserts a `block_log` row with
  `foodId`, `foodGrams` and the macro grams (`grams / 100 × per-100 g`), `quickAdd = false`;
  returns the entry ID for Undo, which deletes it. Remove (decision 7) deletes the row and
  keeps a copy for Undo, which reinserts it.
- `NutritionDay` gains the day's food entries (ID, food name in the app's language, grams,
  macro grams, time) for Logged today.

## Technical Choices

- JSON asset plus seeder over a prepopulated database: see decision 1.
- No FTS4: 200 rows; a `LIKE` on a normalised column is fast enough and handles accents,
  which FTS4's default tokenizer doesn't.
- The asset is made by `tools/usda/build_foods.py` (Python 3, standard library only) from
  USDA's SR Legacy and Foundation CSV downloads and `tools/usda/foods.csv` (the hand-picked
  `fdcId`s with short English and Croatian names). Run by hand; output committed.
- Kotlin serialization (already in the project) parses the asset.

## Risks

- The keyboard covering the sheet's Add button: the sheet uses `imePadding()` and scrolls.
- Large font scale: the macro line wraps; rows grow with content (no fixed heights).
- The database version may clash with change 0017 (Progress); the second to merge
  renumbers its migration and schema file.
- USDA names and values: SR Legacy is frozen (2018), Foundation is updated twice a year;
  the script records each food's source dataset so a refresh is a re-run.
