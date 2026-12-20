# Spec delta: nutrition

## ADDED Requirements

### Requirement: Logged today lists foods

Logged today SHALL list each food added today on its own row, ordered by time with the
"Added with buttons" row, showing the food's name, grams, time and its blocks or grams by
the Tracking choice. Each food row SHALL have a Remove icon button that removes the entry and
offers Undo in the snackbar.

#### Scenario: A food row can be removed and brought back

- **GIVEN** a Training day in Blocks with 222 g of "Chicken, breast, boneless, skinless, raw"
  added (Protein "2 / 4", "249 / 1670 kcal")
- **WHEN** the user taps the Remove icon button on its row in Logged today
- **THEN** the row is gone, Protein shows "0 / 4", the kcal line "0 / 1670 kcal", and the
  snackbar says "Removed: Chicken, breast, boneless, skinless, raw"
- **AND** Undo brings the row back with "222 g", Protein "2 / 4" and "249 / 1670 kcal"
- **VERIFY** flow `.maestro/food/remove-food.yaml`

## MODIFIED Requirements

### Requirement: Logged food is stored as grams

Each logged entry SHALL store absolute protein, carb and fat grams and its kcal for its date,
whether it was logged from a food or as a quick add. A day's totals SHALL be the sum of its
entries' grams and kcal and SHALL update as entries are added or removed.

#### Scenario: Today's totals add up food and quick adds

- **GIVEN** today has 150 g of a food with 130 kcal, 20 g protein, 0 g carbs and 5 g fat per
  100 g, logged as 195 kcal, 30 g protein and 7.5 g fat, and a quick add of 0 g protein,
  60 g carbs, 0 g fat, logged as 276 kcal (60 × 4 plus the hidden share)
- **AND** yesterday has a quick add of 50 g protein
- **WHEN** today's totals are read
- **THEN** they are 471 kcal, 30 g protein, 60 g carbs and 7.5 g fat
- **AND** after the quick add is removed, the totals update to 195 kcal, 30 g, 0 g and 7.5 g
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`: no screen shows
  totals yet)

#### Scenario: A day with nothing logged totals zero

- **GIVEN** nothing is logged today
- **WHEN** today's totals are read
- **THEN** they are 0 kcal, 0 g protein, 0 g carbs and 0 g fat
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`)

### Requirement: Blocks today

Nutrition today SHALL show one row each for protein, carbs and fat with the blocks eaten
today, the day's target, and "x to go", "Goal reached" or "x over goal". The rows SHALL
have −, +½ and +1 buttons that change today's blocks by half or one block, stored as grams.

#### Scenario: A day with nothing logged shows zero against the target

- **GIVEN** onboarding just finished with Training at 1700 kcal (4 / 5 / 5 blocks) and Rest
  at 1500 kcal (4 / 4 / 4), at 25 / 30 / 10 g per block, as every scenario here starts
  (helper `.maestro/_peak/start-on-nutrition.yaml`)
- **WHEN** the user opens the Nutrition tab
- **THEN** the chip shows "Training day"
- **AND** Protein shows "0 / 4" and "4 to go", Carbs "0 / 5" and "5 to go", Fat "0 / 5"
  and "5 to go"
- **AND** the estimate shows "0 / 1670 kcal · 0 g protein"
- **AND** Logged today shows "Nothing logged yet", and Quick log shows "Save meals you eat
  often and log them here in one tap."
- **AND** each row's − is disabled
- **VERIFY** flow `.maestro/nutrition/first-day.yaml`

#### Scenario: +1 and +½ add blocks and update the estimate

- **GIVEN** a Training day with nothing logged
- **WHEN** the user taps +1 on Protein and +½ on Carbs
- **THEN** Protein shows "1 / 4" and "3 to go", and Carbs "½ / 5" and "4½ to go"
- **AND** the estimate shows "184 / 1670 kcal · 25 g protein" (25 g protein and 15 g carbs,
  160 kcal plus the hidden share)
- **AND** Logged today shows one entry, "Added with buttons", with "1 P · ½ C"
- **VERIFY** flow `.maestro/nutrition/log-blocks.yaml`

#### Scenario: − takes back half a block, down to zero

- **GIVEN** a Training day where +1 was tapped on Protein
- **WHEN** the user taps − on Protein twice
- **THEN** after the first tap Protein shows "½ / 4" and "3½ to go"
- **AND** after the second it shows "0 / 4", its − is disabled, and Logged today shows
  "Nothing logged yet"
- **VERIFY** flow `.maestro/nutrition/minus.yaml`

#### Scenario: Reaching and passing the goal

- **GIVEN** a Training day with nothing logged
- **WHEN** the user taps +1 on Protein four times, then once more
- **THEN** after four taps Protein shows "4 / 4" and "Goal reached"
- **AND** after the fifth it shows "5 / 4" and "1 over goal", with the fifth pip striped in
  the protein colour, not red
- **VERIFY** flow `.maestro/nutrition/over-goal.yaml` (the pip's look from its screenshot,
  checked in the report)

### Requirement: Switching today's day type

The day chip SHALL show today's day type, and today's targets SHALL be that day type's.
Tapping the chip SHALL open a "Today is…" sheet that lists every day type and an "Edit my
regimen" row. Picking a type SHALL switch today to it, keeping the logs.

#### Scenario: The chip switches today to Rest and back

- **GIVEN** a Training day with +1 Protein logged
- **WHEN** the user taps the "Training day" chip and picks "Rest day"
- **THEN** it shows "Rest day", Carbs shows "0 / 4", Fat "0 / 4", and the estimate
  "115 / 1430 kcal · 25 g protein"
- **AND** Protein still shows "1 / 4"
- **AND** tapping the chip and picking "Training day" shows "Training day" and Carbs "0 / 5"
- **VERIFY** flow `.maestro/nutrition/day-type-switch.yaml`

#### Scenario: Picking a custom day type for today

- **GIVEN** a day type "Refeed" with 4 / 8 / 2 blocks, on a Training day
- **WHEN** the user taps the day chip and picks "Refeed"
- **THEN** the chip shows "Refeed", and Carbs shows "0 / 8" and Fat "0 / 2"
- **VERIFY** flow `.maestro/nutrition/custom-day-type.yaml`

### Requirement: Macros today

In Calories and macros, Nutrition today SHALL show a "Macros today" section led by the day's
kcal, eaten against target with the kcal to go, then one row per macro with grams eaten
against the target grams (blocks × block size) and "x g to go", "Goal reached" or "x g over
goal". The day's kcal SHALL be the one Blocks shows; the kcal target SHALL be the day type's
saved kcal, else the blocks' kcal. Blocks SHALL NOT be shown.

#### Scenario: A day with nothing logged shows grams and kcal

- **GIVEN** onboarding just finished with Training 4 / 5 / 5 blocks at 25 / 30 / 10 g per
  block (helper `.maestro/_peak/start-on-nutrition.yaml`), and Tracking set to Calories and
  macros (helper `.maestro/_peak/use-macros.yaml`)
- **WHEN** the user opens the Nutrition tab
- **THEN** the chip shows "Training day" and the section "Macros today" shows
  "0 / 1700 kcal" and "1700 kcal to go" (the 1700 kcal the helper saved Training
  with; Blocks shows 1670, the blocks' kcal)
- **AND** Protein shows "0 / 100 g" and "100 g to go", Carbs "0 / 150 g" and "150 g to go",
  Fat "0 / 50 g" and "50 g to go"
- **AND** no "1 block = …" line and no "/ 4"-style block count shows
- **VERIFY** flow `.maestro/nutrition/macros-first-day.yaml`

#### Scenario: Passing the goal in grams

- **GIVEN** a Training day in Calories and macros with nothing logged
- **WHEN** the user taps the largest + on Protein (one block, "+25 g") four times, then once more
- **THEN** after four taps Protein shows "100 / 100 g" and "Goal reached"
- **AND** after the fifth it shows "125 / 100 g" and "25 g over goal", with the bar's extra
  striped in the protein colour, not red
- **VERIFY** flow `.maestro/nutrition/macros-over-goal.yaml` (the bar's look from its
  screenshot, checked in the report)

#### Scenario: The goal's kcal is the target in Calories and macros, the blocks' in Blocks

- **GIVEN** onboarding finished with the sample person (Male, 25, 186 cm, 94.1 kg, On my
  feet) and Lose weight on Standard, so Training was saved with 2180 kcal and 6 / 6 / 6
  blocks
- **WHEN** the user opens Nutrition on a Training day in Blocks, then switches Tracking to
  Calories and macros
- **THEN** Blocks shows "0 / 2140 kcal" (the blocks' kcal)
- **AND** Macros today shows "0 / 2180 kcal" and "2180 kcal to go"
- **AND** after raising Training's protein to 7 blocks in My regimen, Macros today shows
  "0 / 2250 kcal" (blocks set by hand: the blocks' kcal)
- **VERIFY** flow `.maestro/nutrition/macros-goal-target.yaml`

### Requirement: Quick log in grams

In Calories and macros, each macro row SHALL keep three buttons that remove half a block and
add half or one block of that macro, labelled in grams of the block size, with the same
snackbar and Undo as in Blocks, in grams. Switching to Blocks SHALL show the same log in
blocks.

#### Scenario: The buttons add grams, and Blocks shows the same log

- **GIVEN** a Training day in Calories and macros with nothing logged, at 25 / 30 / 10 g per
  block
- **WHEN** the user taps "+25 g" on Protein and "+15 g" on Carbs
- **THEN** Protein shows "25 / 100 g" and "75 g to go", and Carbs "15 / 150 g" and
  "135 g to go"
- **AND** the kcal line shows "184 / 1700 kcal" and "1516 kcal to go"
- **AND** the snackbar said "Logged: +15 g carbs", and Logged today shows "Added with
  buttons" with "25 g P · 15 g C"
- **AND** after switching Tracking to Blocks, Protein shows "1 / 4" and Carbs "½ / 5"
- **VERIFY** flow `.maestro/nutrition/macros-log.yaml`

### Requirement: Home shows today's grams

In Calories and macros, Home's Nutrition today card SHALL show grams eaten against the target
grams for each macro and the day's kcal against the target Macros today shows, and SHALL keep its "Log first
meal" state until something is logged today.

#### Scenario: Home's card in grams follows what was logged

- **GIVEN** a Training day in Calories and macros with nothing logged
- **WHEN** the user opens Home
- **THEN** the card shows "Training day" and "Log first meal"
- **AND** after "+25 g" on Protein and "+5 g" on Fat on Nutrition today and going back to
  Home, the card shows Protein "25 / 100 g", Carbs "0 / 150 g", Fat "5 / 50 g" and
  "167 / 1700 kcal"
- **VERIFY** flow `.maestro/nutrition/home-card-macros.yaml`
