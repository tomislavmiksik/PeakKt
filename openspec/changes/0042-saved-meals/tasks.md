# Tasks: 0042 Saved meals

## 1. Data and logic

- [ ] 1.1 Room 13: slot and day types on `saved_meal`, kcal on `saved_meal_item`; `MigrationTest` 12 → 13
- [ ] 1.2 `SavedMealRepository` with unit tests
- [ ] 1.3 `NutritionRepository.logMeal` and `undoLogMeal` with unit tests

## 2. Screens

- [ ] 2.1 Add food for a meal
- [ ] 2.2 `SavedMealsViewModel` with unit tests
- [ ] 2.3 Saved meals screen, card and editor, with previews
- [ ] 2.4 Nutrition: All meals, the "Logged" snackbar and its Undo; navigation
- [ ] 2.5 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [ ] 3.1 `nutrition/meals-empty`, `meals-create`, `meals-filter`, `meals-log-undo`, `meals-past-day`, `meals-edit-delete`, `meals-macros`

## 4. Changelog, checks and verification

- [ ] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-117
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 Flows on emulator-5558: `nutrition`, `food`, `local-data`; report under `.agents/runs/0042-saved-meals/`

## Notes

- 2026-12-23: Split in two: this change, and 0043 for the Quick log chips.
