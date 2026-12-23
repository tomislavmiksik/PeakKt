# Design: 0042 Saved meals

Behaviour and decisions are in [proposal.md](proposal.md) and the specs.

## Data

- `peak_database` version 13, `AutoMigration(12, 13)` with a spec that fills the new kcal from the foods:
  - `saved_meal.slot` TEXT, nullable; `saved_meal.onTraining`, `saved_meal.onRest`, both 1 by default;
  - `saved_meal_item.kcal` REAL, 0 by default, then `foodGrams / 100 × food.kcalPer100g`.
- No slot, meal or meal ID in `block_log` (0016's F5). A meal's foods are ordinary food entries.
- `SavedMealRepository`: `meals`, `save(meal)`, `delete(meal)`. Saving a changed meal replaces its items
  in one transaction. A food new to Peak's database is copied there on Save, with the code logging uses
  (`FoodDao.localIdOf`, moved out of `NutritionRepositoryImpl`).
- `MealItem` holds the food, its grams, and the kcal and macros of those grams. Changing the grams works
  them out from the food again; anything else keeps them.
- The editor makes only food items. An item without a food (allowed by the tables) isn't read, since
  nothing creates one.
- `NutritionRepository.logMeal(date, meal)`: one transaction that stores the date's planned target when it
  has none (as `addFood`), then one `block_log` row per item, all with the same time. It returns
  `MealLogUndo` with the entry IDs; `undoLogMeal` deletes those that still exist. Entries with the same
  time are read in the order they were added (`ORDER BY timestamp, id`).
- Export and import: untouched. A logged meal exports as its foods. Backup: `peak_database` is backed up
  whole (`backup_rules.xml`, `data_extraction_rules.xml`), so meals are in it.

## Screens

`ui/meals/`: `SavedMealsScreen`, `SavedMealsViewModel`, `components/MealCard`, `components/MealEditorSheet`.

- Header with Back; under it "1 block = 25 g protein · 30 g carbs · 10 g fat" (Blocks only, with the
  shown day's sizes) and, for a past day, "Logs to …".
- States: loading (a spinner), error with Retry (never the empty state), empty, list, and "No meals for
  this day type" under a chip with no match.
- "New meal" floats over the list as Nutrition's Add food does; the list ends clear of it
  (`fabClearance`).
- Chips use the macro colours' soft fills, as My regimen's do. Zeros are left out: below 0.05 blocks, or
  below half a gram.
- Long names and food lists wrap. Card foods stop at three lines, and TalkBack still reads all of them.
- The editor is a `ModalBottomSheet` that scrolls, with `imePadding`. A failed save shows inside it, since
  a snackbar would be under it.
- Blocks use `BlockFormat` (decimal comma in Croatian). No string here has a count that needs plurals.

Test IDs: `nutrition-all-meals`; `meals-back`, `meals-title`, `meals-block-sizes`, `meals-log-day`,
`meals-filter-<all|training|rest>`, `meals-no-match`, `meals-new`; `meal-<id>` with `-name`, `-info`,
`-foods`, `-protein`, `-carb`, `-fat`, `-log`; `meal-editor-title`, `-name`, `-slot`, `-training`, `-rest`,
`-add-food`, `-total-kcal`, `-total-<macro>`, `-cancel`, `-save`, `-delete`, `-error`;
`meal-editor-item-<n>` with `-name`, `-amount`, `-grams`, `-remove`; `meal-grams-field`, `-ok`, `-cancel`;
`meal-delete-title`, `-confirm`, `-cancel`.

## Navigation

- `SavedMealsRoute(date)` from Nutrition; `date` is the past day shown, or null for today. It counts as the
  Nutrition tab. Log pops back to Nutrition.
- `AddFoodRoute(forMeal = true)` from the editor. The editor's draft lives in `SavedMealsViewModel`, which
  stays while Add food is on top.
- `MealNotices` (a singleton, like `AddedFoodNotices`) carries the picked food back to the editor and the
  logged meal to Nutrition's snackbar.
- If Android stops the app while Add food is open, the draft is lost and the picked food starts a new one.

## Risks

- The editor's draft isn't kept when Android stops the app. The app's other sheets don't either.
