# Spec delta: food

## Purpose

The foods Peak knows and the Add food screen: the built-in USDA foods that work without
internet, searching them in English and Croatian, choosing grams on the selected food
sheet, and adding a food with its kcal to today's log.

Test data for every scenario: the built-in USDA Foundation food 2646170 "Chicken, breast,
boneless, skinless, raw" (Croatian "Pileća prsa, bez kosti i kože, sirova") at 112 kcal,
22.5 g protein, 0 g carbs and 1.93 g fat per 100 g (`app/src/main/assets/foods/`), and the
targets of `.maestro/_peak/start-on-nutrition.yaml`: Training 4 / 5 / 5 blocks at
25 / 30 / 10 g per block, 1670 kcal.

## ADDED Requirements

### Requirement: Built-in foods without internet

Peak SHALL ship every generic food of USDA FoodData Central's SR Legacy and Foundation
datasets (about 8,200) with kcal, protein, carbs and fat per 100 g, available from the first
launch, after an update and without internet. Add food SHALL show "Data: USDA FoodData
Central".

#### Scenario: A fresh install finds a built-in food without internet

- **GIVEN** onboarding just finished on a fresh install, and the emulator in airplane mode
- **WHEN** the user taps "Log first meal" on Home and types "chicken breast raw"
- **THEN** Add food lists "Chicken, breast, boneless, skinless, raw" with "112 kcal · 23 g P ·
  0 g C · 2 g F per 100 g" and "1 P = 111 g"
- **AND** the footer shows "Data: USDA FoodData Central"
- **VERIFY** flow `.maestro/food/search-offline.yaml`

#### Scenario: Before anything is typed, generic foods show A–Z

- **GIVEN** onboarding just finished, with the app in English
- **WHEN** the user opens Add food from Nutrition today's Add food button
- **THEN** the list starts with "Abiyuch, raw", then "Acerola juice, raw"
- **AND** no restaurant or US brand entry (such as "APPLEBEE'S, …") is among the first rows
- **AND** the list keeps loading as the user scrolls (checked by the instrumented test
  `FoodCatalogSeederTest`: a flow can't scroll 8,000 rows)
- **VERIFY** flow `.maestro/food/browse.yaml`

### Requirement: Food list updates without an app release

When a food list address is set for the build, Peak SHALL check it at start for a newer
version of the food list and of the Croatian names, download what is newer and fill the
catalogue from it. Without an address, or when the check fails, Peak SHALL keep the list it
has, and nothing on screen SHALL change.

#### Scenario: A newer list on the server replaces the bundled one

- **GIVEN** the bundled list at version 1 and a server manifest offering foods version 2
  and Croatian names version 1
- **WHEN** Peak starts
- **THEN** it downloads the foods file only, and the catalogue holds version 2's values
- **AND** with no address set, or the server unreachable, nothing is downloaded and the
  catalogue keeps version 1
- **VERIFY** manual (checked by the unit test `FoodCatalogUpdaterTest` with a fake server:
  there is no server address yet)

### Requirement: Search in both languages

Search SHALL match every typed word as the start of a word in a food's English or Croatian
name, in any order, ignoring case and accents. Generic foods SHALL come before restaurant
and brand entries. Foods SHALL show their Croatian name when the app is in Croatian and
they have one, else their English name.

#### Scenario: Croatian names and searching without accents

- **GIVEN** the app's language set to Hrvatski (helper `.maestro/_peak/set-language.yaml`)
- **WHEN** the user opens Add food and types "pileca prsa sirova"
- **THEN** the list shows "Pileća prsa, bez kosti i kože, sirova"
- **AND** after clearing the field and typing "chicken breast raw", it shows "Pileća prsa,
  bez kosti i kože, sirova" too
- **AND** a food without a Croatian name yet, "Abiyuch, raw", shows in English
- **VERIFY** flow `.maestro/food/search-croatian.yaml`

#### Scenario: Words in any order, generic foods first

- **GIVEN** Add food is open, in English
- **WHEN** the user types "raw breast chicken"
- **THEN** the list shows "Chicken, breast, boneless, skinless, raw"
- **AND** after typing "fried chicken" instead, generic entries come before "KFC, Fried
  Chicken, …" and "POPEYES, …"
- **VERIFY** flow `.maestro/food/search-words.yaml`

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
- **WHEN** the user opens Add food, searches "chicken breast raw" and taps "Chicken, breast,
  boneless, skinless, raw"
- **THEN** the sheet shows "100 g", "100 g is 112 kcal", Protein "23 g · 0.9 P" and
  Fat "2 g · 0.2 F", and the chip "1 P = 111 g"
- **AND** after tapping + it shows "110 g" and "110 g is 123 kcal"
- **AND** after tapping − twice it shows "90 g"
- **VERIFY** flow `.maestro/food/grams-stepper.yaml`

#### Scenario: Block shortcuts set the grams

- **GIVEN** the sheet for "Chicken, breast, boneless, skinless, raw" in Blocks
- **WHEN** the user taps "2 P · 222 g"
- **THEN** the field shows "222 g", the preview "222 g is 249 kcal" and Protein
  "50 g · 2 P"
- **AND** the shortcuts read "½ P · 56 g", "1 P · 111 g" and "2 P · 222 g"
- **VERIFY** flow `.maestro/food/block-shortcuts.yaml`

#### Scenario: Grams out of range disable Add

- **GIVEN** the sheet for "Chicken, breast, boneless, skinless, raw"
- **WHEN** the user clears the grams field and types "2500"
- **THEN** Add is disabled and the field says "1 to 2000 g"
- **AND** after typing "0" instead, Add is still disabled, and after "150" it is enabled
- **VERIFY** flow `.maestro/food/grams-range.yaml`

### Requirement: Adding a food to today

Add SHALL log the food's exact grams with its kcal (the food's kcal per 100 g × grams) and
its protein, carb and fat grams to today, return to Nutrition today and show "Added:
<name> · <grams> g" with Undo, which removes that entry.

#### Scenario: Adding chicken counts its blocks and kcal today

- **GIVEN** a Training day in Blocks with nothing logged
- **WHEN** the user opens Add food, picks "Chicken, breast, boneless, skinless, raw", taps
  "2 P · 222 g" and "Add to today"
- **THEN** Nutrition today shows the snackbar "Added: Chicken, breast, boneless, skinless,
  raw · 222 g"
- **AND** Protein shows "2 / 4" and "2 to go", Fat "0.4 / 5", and the kcal line
  "249 / 1670 kcal · 50 g protein"
- **AND** Logged today shows the food with "222 g" and "2 P · 0.4 F"
- **AND** Home's card shows Protein "2 / 4"
- **VERIFY** flow `.maestro/food/add-to-today.yaml`

#### Scenario: Undo removes the added food

- **GIVEN** a Training day where +1 Protein was tapped
- **WHEN** the user adds 222 g of "Chicken, breast, boneless, skinless, raw" and taps Undo
  in the snackbar
- **THEN** Protein shows "1 / 4", the kcal line "115 / 1670 kcal · 25 g protein", and Logged
  today shows only "Added with buttons"
- **VERIFY** flow `.maestro/food/add-undo.yaml`

#### Scenario: Adding in Calories and macros counts grams and kcal

- **GIVEN** a Training day in Calories and macros (helper `.maestro/_peak/use-macros.yaml`)
  with nothing logged
- **WHEN** the user opens "Chicken, breast, boneless, skinless, raw", types "200" and taps
  "Add to today"
- **THEN** Protein shows "45 / 100 g" and "55 g to go", and the kcal line "224 / 1700 kcal"
  and "1476 kcal to go"
- **AND** Logged today shows the food with "200 g" and "45 g P · 4 g F"
- **AND** (pending decision F8) the sheet showed no "1 P = …" chip and no block shortcuts,
  and its preview showed Protein "45 g" without blocks
- **VERIFY** flow `.maestro/food/add-macros.yaml`
