# Tasks: 0042 Saved meals

## 1. Data and logic

- [x] 1.1 Room 13: slot and day types on `saved_meal`, kcal on `saved_meal_item`; `MigrationTest` 12 → 13
- [x] 1.2 `SavedMealRepository` with unit tests
- [x] 1.3 `NutritionRepository.logMeal` and `undoLogMeal` with unit tests

## 2. Screens

- [x] 2.1 Add food for a meal
- [x] 2.2 `SavedMealsViewModel` with unit tests
- [x] 2.3 Saved meals screen, card and editor, with previews
- [x] 2.4 Nutrition: All meals, the "Logged" snackbar and its Undo; navigation
- [x] 2.5 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [x] 3.1 `nutrition/meals-empty`, `meals-create`, `meals-filter`, `meals-log-undo`, `meals-past-day`, `meals-edit-delete`, `meals-macros`

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-117
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558: `nutrition`, `food`, `local-data`; report under `.agents/runs/0042-saved-meals/`

## Notes

- 2026-12-23: Split in two: this change, and 0043 for the Quick log chips.
- 2026-12-23: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (522 unit
  tests), and `MigrationTest` and `NutritionDaoTest` on emulator-5558.
- 2026-12-23: Flows on emulator-5558 (prodRelease, 8c4698a): `nutrition`, `food`, `local-data`, `smoke`
  and `shared-ui/bottom-nav-tabs`, 52 of 52 passed. Report:
  `.agents/runs/0042-saved-meals/report.md` (not committed).
- 2026-12-23: By hand on emulator-5558: the list, the editor and the grams dialog in dark theme, and in
  Croatian at font size 1.3; nothing cut off.
- 2026-12-23: Seen on the way, not changed: a food with traces of a macro reads "0 P · 0.8 C · 0 F" in
  Logged today, because only exact zeros are left out there. Saved meals leaves them out.
- 2026-12-23: New strings for Tomislav's review:

| Key | English | Croatian |
|---|---|---|
| `nutrition_all_meals` | All meals | Svi obroci |
| `nutrition_snackbar_meal_logged` | Logged: %1$s · %2$s | Upisano: %1$s · %2$s |
| `add_food_add_meal` | Add to meal | Dodaj u obrok |
| `meals_title` | Saved meals | Spremljeni obroci |
| `meals_block_equals` | 1 block = | 1 blok = |
| `meals_log_day` | Logs to %1$s | Upisuje se za %1$s |
| `meals_filter_all` | All | Svi |
| `meals_no_match` | No meals for this day type. | Nema obroka za ovu vrstu dana. |
| `meals_days_both` | both day types | obje vrste dana |
| `meals_days_training` | training day | dan treninga |
| `meals_days_rest` | rest day | dan odmora |
| `meals_kcal` | %1$d kcal | %1$d kcal |
| `meals_food` | %1$s %2$s g | %1$s %2$s g |
| `meals_log` | Log | Upiši |
| `meals_log_description` | Log %1$s | Upiši %1$s |
| `meals_log_failed` | Couldn't log the meal. Try again. | Obrok nije upisan. Pokušaj ponovno. |
| `meals_new` | New meal | Novi obrok |
| `meals_edit_action` | edit the meal | uredi obrok |
| `meals_error` | Couldn't load your meals. | Tvoji obroci nisu se učitali. |
| `meals_error_body` | Your saved meals are still on this phone. | Spremljeni obroci i dalje su na ovom mobitelu. |
| `meals_empty_title` | No saved meals yet | Još nema spremljenih obroka |
| `meals_empty_body` | Save the meals you eat often. Then log them in one tap from Nutrition. | Spremi obroke koje često jedeš pa ih u Prehrani upisuj jednim dodirom. |
| `meals_create_first` | Create first meal | Napravi prvi obrok |
| `meals_editor_edit` | Edit meal | Uredi obrok |
| `meals_editor_name` | Meal name | Naziv obroka |
| `meals_editor_slot` | When (optional) | Kada (neobavezno) |
| `meals_editor_slot_hint` | Breakfast, 16:30… | Doručak, 16:30… |
| `meals_editor_total` | Whole meal · %1$d kcal | Cijeli obrok · %1$d kcal |
| `meals_editor_grams` | Change the grams of %1$s, now %2$s g | Promijeni grame, %1$s: sada %2$s g |
| `meals_delete_title` | Delete “%1$s”? | Izbrisati „%1$s”? |
| `meals_delete_body` | What you logged from it stays. This can’t be undone. | Ono što je iz njega upisano ostaje. Ovo se ne može poništiti. |
