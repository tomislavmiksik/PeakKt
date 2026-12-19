# Spec delta: food

## Purpose

The foods Peak knows and the Add food screen: the built-in USDA foods that work without
internet, searching them, choosing grams on the selected food sheet, and adding a food to
today's log.

Test data for every scenario: the built-in food "Chicken breast, raw" (Croatian "Pileća
prsa, sirova"; USDA SR Legacy fdcId 171477) at 120 kcal, 22.5 g protein, 0 g carbs and
2.6 g fat per 100 g, as in the bundled asset (values confirmed against the asset when it is
built), and the targets of `.maestro/_peak/start-on-nutrition.yaml`: Training 4 / 5 / 5
blocks at 25 / 30 / 10 g per block.

## ADDED Requirements

### Requirement: Built-in foods without internet

Peak SHALL ship about 200 foods from USDA FoodData Central with kcal, protein, carbs and fat
per 100 g, available from the first launch, after an update and without internet. Add food
SHALL show the attribution "Data: USDA FoodData Central".

#### Scenario: A fresh install finds a built-in food without internet

- **GIVEN** onboarding just finished on a fresh install, and the emulator in airplane mode
- **WHEN** the user taps "Log first meal" on Home and types "chicken breast"
- **THEN** Add food lists "Chicken breast, raw" with "120 kcal · 23 g P · 0 g C · 3 g F per
  100 g" and "1 P = 111 g"
- **AND** the footer shows "Data: USDA FoodData Central"
- **VERIFY** flow `.maestro/food/search-offline.yaml`

#### Scenario: Before anything is typed, all foods show A–Z

- **GIVEN** onboarding just finished
- **WHEN** the user opens Add food from Nutrition today's Add food button
- **THEN** the list shows built-in foods in alphabetical order, starting with the first
  name of the bundled asset in A–Z order
- **VERIFY** flow `.maestro/food/browse.yaml`

### Requirement: Search in both languages

Search SHALL match any part of a food's English or Croatian name, ignoring case and accents,
and SHALL list names that start with the text first. Foods SHALL show their name in the
app's language.

#### Scenario: Croatian names and searching without accents

- **GIVEN** the app's language set to Hrvatski (helper `.maestro/_peak/set-language.yaml`)
- **WHEN** the user opens Add food and types "pileca prsa"
- **THEN** the list shows "Pileća prsa, sirova"
- **AND** after clearing the field and typing "chicken breast", it shows "Pileća prsa,
  sirova" too
- **VERIFY** flow `.maestro/food/search-croatian.yaml`

#### Scenario: No results

- **GIVEN** Add food is open
- **WHEN** the user types "xyzzy"
- **THEN** it shows "No results for “xyzzy”" and "Try a simpler word, or check the
  spelling."
- **AND** after clearing the field, the A–Z list is back
- **VERIFY** flow `.maestro/food/no-results.yaml`

### Requirement: Grams on the selected food

Tapping a food SHALL open a sheet with its per-100 g values, a grams field starting at 100 g
with − and + in 10 g steps, ½, 1 and 2 block shortcuts for its main macro in Blocks, and a
preview of the kcal and each macro for the grams. Grams outside 1 to 2000 SHALL disable Add.

#### Scenario: The stepper changes the grams and the preview

- **GIVEN** a Training day in Blocks with nothing logged
- **WHEN** the user opens Add food, searches "chicken breast" and taps "Chicken breast, raw"
- **THEN** the sheet shows "100 g", "100 g is 120 kcal", Protein "23 g · 0.9 P" and
  Fat "3 g · 0.3 F", and the chip "1 P = 111 g"
- **AND** after tapping + it shows "110 g" and "110 g is 132 kcal"
- **AND** after tapping − twice it shows "90 g"
- **VERIFY** flow `.maestro/food/grams-stepper.yaml`

#### Scenario: Block shortcuts set the grams

- **GIVEN** the sheet for "Chicken breast, raw" in Blocks
- **WHEN** the user taps "2 P · 222 g"
- **THEN** the field shows "222 g", the preview "222 g is 266 kcal" and Protein
  "50 g · 2 P"
- **AND** the shortcuts read "½ P · 56 g", "1 P · 111 g" and "2 P · 222 g"
- **VERIFY** flow `.maestro/food/block-shortcuts.yaml`

#### Scenario: Grams out of range disable Add

- **GIVEN** the sheet for "Chicken breast, raw"
- **WHEN** the user clears the grams field and types "2500"
- **THEN** Add is disabled and the field says "1 to 2000 g"
- **AND** after typing "0" instead, Add is still disabled, and after "150" it is enabled
- **VERIFY** flow `.maestro/food/grams-range.yaml`

### Requirement: Adding a food to today

Add SHALL log the food's exact grams with its protein, carb and fat grams to today, return to
Nutrition today and show "Added: <name> · <grams> g" with Undo, which removes that entry.

#### Scenario: Adding chicken counts its blocks today

- **GIVEN** a Training day in Blocks with nothing logged
- **WHEN** the user opens Add food, picks "Chicken breast, raw", taps "2 P · 222 g" and
  "Add to today"
- **THEN** Nutrition today shows the snackbar "Added: Chicken breast, raw · 222 g"
- **AND** Protein shows "2 / 4" and "2 to go", Fat "0.6 / 5", and the estimate
  "~290 / 1670 kcal · 50 g protein"
- **AND** Logged today shows "Chicken breast, raw" with "222 g" and "2 P · 0.6 F"
- **AND** Home's card shows Protein "2 / 4"
- **VERIFY** flow `.maestro/food/add-to-today.yaml`

#### Scenario: Undo removes the added food

- **GIVEN** a Training day where +1 Protein was tapped
- **WHEN** the user adds 222 g of "Chicken breast, raw" and taps Undo in the snackbar
- **THEN** Protein shows "1 / 4" and Logged today shows only "Added with buttons"
- **VERIFY** flow `.maestro/food/add-undo.yaml`

#### Scenario: Adding in Calories and macros shows grams only

- **GIVEN** a Training day in Calories and macros (helper `.maestro/_peak/use-macros.yaml`)
  with nothing logged
- **WHEN** the user opens "Chicken breast, raw"
- **THEN** the sheet shows no "1 P = …" chip and no block shortcuts, and the preview shows
  Protein "23 g" without blocks
- **AND** after typing "200" and tapping "Add to today", Protein shows "45 / 100 g" and
  "55 g to go", the kcal line "~260 / 1670 kcal", and Logged today "45 g P · 5 g F"
- **VERIFY** flow `.maestro/food/add-macros.yaml`
