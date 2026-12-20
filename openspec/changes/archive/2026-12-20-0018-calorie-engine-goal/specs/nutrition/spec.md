# Spec delta: nutrition

## MODIFIED Requirements

### Requirement: Macros today

In Calories and macros, Nutrition today SHALL show a "Macros today" section led by the day's
kcal, eaten against target with the kcal to go, then one row per macro with grams eaten
against the target grams (blocks × block size) and "x g to go", "Goal reached" or "x g over
goal". The kcal target SHALL be the day type's saved kcal, else the blocks' kcal. Blocks
SHALL NOT be shown.

#### Scenario: A day with nothing logged shows grams and kcal

- **GIVEN** onboarding just finished with Training 4 / 5 / 5 blocks at 25 / 30 / 10 g per
  block (helper `.maestro/_peak/start-on-nutrition.yaml`), and Tracking set to Calories and
  macros (helper `.maestro/_peak/use-macros.yaml`)
- **WHEN** the user opens the Nutrition tab
- **THEN** the chip shows "Training day" and the section "Macros today" shows
  "~0 / 1700 kcal" and "1700 kcal to go" (the 1700 kcal the helper saved Training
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
- **THEN** Blocks shows "~0 / 2140 kcal" (the blocks' kcal)
- **AND** Macros today shows "~0 / 2180 kcal" and "2180 kcal to go"
- **AND** after raising Training's protein to 7 blocks in My regimen, Macros today shows
  "~0 / 2250 kcal" (blocks set by hand: the blocks' kcal)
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
- **AND** the kcal line shows "~180 / 1700 kcal" and "1520 kcal to go"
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
  "~170 / 1700 kcal"
- **VERIFY** flow `.maestro/nutrition/home-card-macros.yaml`
