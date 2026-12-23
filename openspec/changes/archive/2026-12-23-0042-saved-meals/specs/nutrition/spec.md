# nutrition

## MODIFIED Requirements

### Requirement: Saved meals

A saved meal SHALL have a name, an optional time or slot, the day types it's for (Training, Rest, both or
neither) and an ordered list of items, each either a food with its grams or a quick add of protein, carb
and fat grams. Each item SHALL keep the kcal and grams of protein, carbs and fat it was saved with, so a
later change of the food doesn't change the meal.

#### Scenario: A saved meal keeps its items in order

- **GIVEN** a saved meal "Post-workout" with oats 80 g, then a quick add of 25 g protein
- **WHEN** the meal is read back
- **THEN** it has the two items in that order with the same grams
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`)

#### Scenario: A food that changes later leaves its meals alone

- **GIVEN** a saved meal with 200 g of a food at 112 kcal per 100 g (224 kcal)
- **WHEN** the food's values become 150 kcal per 100 g, and the meal is renamed and saved
- **THEN** the meal still has 224 kcal
- **VERIFY** manual (checked by the unit test `SavedMealRepositoryImplTest`: Peak has no screen that
  changes a food)

#### Scenario: Updating from database version 12 keeps saved meals

- **GIVEN** a database at version 12 with a meal "Breakfast" of 150 g of a food at 60 kcal per 100 g
- **WHEN** the app opens it with database version 13
- **THEN** the meal is for both day types, has no slot, and its food has 90 kcal
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't install an older
  build mid-flow)

## ADDED Requirements

### Requirement: Saved meals screen

Nutrition's Quick log card SHALL open Saved meals with "All meals". The screen SHALL list the saved meals
by name, each with its slot, day types, kcal, foods with grams, and its blocks (grams in Calories and
macros), and SHALL filter them by day type with the chips All, Training day and Rest day. Without meals
it SHALL offer to create the first one.

#### Scenario: No saved meals yet

- **GIVEN** a Training day in Blocks with nothing logged and no saved meals
- **WHEN** the user taps All meals on Nutrition's Quick log card
- **THEN** Saved meals shows "No saved meals yet" and "Create first meal", without chips
- **AND** "Create first meal" opens the editor "New meal" with Save off
- **VERIFY** flow `.maestro/nutrition/meals-empty.yaml`

#### Scenario: The chips filter by day type

- **GIVEN** the meals "Chicken lunch" for both day types and "Banana" for Training only
- **WHEN** the user taps Rest day, then Training day
- **THEN** Rest day shows only "Chicken lunch", and Training day shows both
- **VERIFY** flow `.maestro/nutrition/meals-filter.yaml`

#### Scenario: Calories and macros shows grams

- **GIVEN** the meal "Chicken lunch" of 200 g chicken breast and 100 g banana, and Tracking set to
  Calories and macros
- **WHEN** the user opens Saved meals and logs it
- **THEN** its card shows "321 kcal" and "46 g P", "23 g C", "4 g F", and no block sizes
- **AND** Nutrition shows "Logged: Chicken lunch · 321 kcal"
- **VERIFY** flow `.maestro/nutrition/meals-macros.yaml`

### Requirement: Meal editor

"New meal" and a tap on a meal's card SHALL open a sheet with the meal's name, slot, day types, foods
with grams, and the whole meal's total. It SHALL save only a meal with a name and at least one food, and
SHALL ask before deleting one.

#### Scenario: Creating a meal

- **GIVEN** no saved meals, at 25 / 30 / 10 g per block
- **WHEN** the user creates "Chicken lunch", when "Lunch", adds 200 g of chicken breast (USDA, 112 kcal,
  22.5 g protein and 1.93 g fat per 100 g) and 100 g of banana (97 kcal, 0.74 / 23 / 0.29 g), and saves
- **THEN** the card shows "Lunch · both day types · 321 kcal", both foods with their grams, and "1.8 P",
  "0.8 C", "0.4 F"
- **AND** the meal is still there after the app is closed and opened again
- **AND** nothing was logged
- **VERIFY** flow `.maestro/nutrition/meals-create.yaml`

#### Scenario: Changing and deleting a meal

- **GIVEN** the meal "Chicken lunch" of 200 g chicken breast and 100 g banana, logged once today
- **WHEN** the user opens it, changes the chicken to 100 g, removes the banana and saves
- **THEN** its card shows "112 kcal" and "0.9 P"
- **AND** after Delete and its confirmation the meal is gone, and today still has 321 kcal
- **VERIFY** flow `.maestro/nutrition/meals-edit-delete.yaml`

### Requirement: Logging a saved meal

Log SHALL add each of the meal's foods to the food log of the day Nutrition shows, with the grams, kcal
and macros the meal keeps, and SHALL return to Nutrition with a snackbar whose Undo removes exactly the
entries it added.

#### Scenario: Log and Undo

- **GIVEN** a Training day with 1 P added with the buttons, 222 g of chicken breast logged, and the meal
  "Chicken lunch" of 200 g chicken breast and 100 g banana
- **WHEN** the user taps Log on it
- **THEN** Nutrition shows "Logged: Chicken lunch · 1.8 P · 0.8 C · 0.4 F", 685 kcal eaten, and the
  chicken and banana as two more rows in Logged today
- **AND** Undo brings back 364 kcal, with the buttons' entry and the 222 g of chicken still there
- **VERIFY** flow `.maestro/nutrition/meals-log-undo.yaml`

#### Scenario: Logging on a past day

- **GIVEN** the meal "Chicken lunch", and Nutrition on yesterday
- **WHEN** the user opens All meals and taps Log
- **THEN** Saved meals says "Logs to" with yesterday's date, and Nutrition returns to yesterday with
  321 kcal
- **AND** today has 0 kcal
- **VERIFY** flow `.maestro/nutrition/meals-past-day.yaml`
