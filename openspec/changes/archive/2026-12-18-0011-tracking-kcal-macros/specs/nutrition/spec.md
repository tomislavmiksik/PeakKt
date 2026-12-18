# Spec delta: nutrition

## ADDED Requirements

### Requirement: Tracking choice

Profile's Tracking row SHALL open the Tracking dialog with Blocks and Calories and macros,
Blocks by default. OK SHALL save the selected option and show it on the row; Cancel and Back
SHALL close the dialog without saving. The choice SHALL be kept after the app restarts and
SHALL NOT change any logged grams.

#### Scenario: Blocks is the default, and Cancel keeps it

- **GIVEN** onboarding just finished (helper `.maestro/_peak/start-on-home.yaml`)
- **WHEN** the user opens Profile from Home's avatar and taps the Tracking row
- **THEN** the row showed "Blocks" before the tap
- **AND** the dialog "Tracking" shows Blocks ("Count P, C and F blocks. Best with a
  regimen.") selected and Calories and macros ("Grams and kcal, like MyFitnessPal.") not
  selected, and "Your logs stay the same. Only how Peak shows them changes."
- **AND** after selecting Calories and macros and tapping Cancel, the row still shows
  "Blocks", and Nutrition today still shows "Blocks today"
- **VERIFY** flow `.maestro/nutrition/tracking-dialog.yaml`

#### Scenario: Choosing Calories and macros is kept after a restart

- **GIVEN** onboarding just finished, with Tracking on Blocks
- **WHEN** the user picks Calories and macros in the Tracking dialog and taps OK
- **THEN** the row shows "Calories and macros", and Nutrition today shows "Macros today"
- **AND** after the app is stopped and started again without clearing its data, the row
  still shows "Calories and macros" and Nutrition today "Macros today"
- **VERIFY** flow `.maestro/nutrition/tracking-switch.yaml`

### Requirement: Macros today

In Calories and macros, Nutrition today SHALL show a "Macros today" section led by the day's
kcal, eaten against target with the kcal to go, then one row per macro with grams eaten
against the target grams (blocks × block size) and "x g to go", "Goal reached" or "x g over
goal". The kcal target and estimate SHALL be the ones Blocks shows. Blocks SHALL NOT be shown.

#### Scenario: A day with nothing logged shows grams and kcal

- **GIVEN** onboarding just finished with Training 4 / 5 / 5 blocks at 25 / 30 / 10 g per
  block (helper `.maestro/_peak/start-on-nutrition.yaml`), and Tracking set to Calories and
  macros (helper `.maestro/_peak/use-macros.yaml`)
- **WHEN** the user opens the Nutrition tab
- **THEN** the chip shows "Training day" and the section "Macros today" shows
  "~0 / 1670 kcal" and "1670 kcal to go"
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
- **AND** the kcal line shows "~180 / 1670 kcal" and "1490 kcal to go"
- **AND** the snackbar said "Logged: +15 g carbs", and Logged today shows "Added with
  buttons" with "25 g P · 15 g C"
- **AND** after switching Tracking to Blocks, Protein shows "1 / 4" and Carbs "½ / 5"
- **VERIFY** flow `.maestro/nutrition/macros-log.yaml`

### Requirement: Home shows today's grams

In Calories and macros, Home's Nutrition today card SHALL show grams eaten against the target
grams for each macro and the day's kcal against its target, and SHALL keep its "Log first
meal" state until something is logged today.

#### Scenario: Home's card in grams follows what was logged

- **GIVEN** a Training day in Calories and macros with nothing logged
- **WHEN** the user opens Home
- **THEN** the card shows "Training day" and "Log first meal"
- **AND** after "+25 g" on Protein and "+5 g" on Fat on Nutrition today and going back to
  Home, the card shows Protein "25 / 100 g", Carbs "0 / 150 g", Fat "5 / 50 g" and
  "~170 / 1670 kcal"
- **VERIFY** flow `.maestro/nutrition/home-card-macros.yaml`
