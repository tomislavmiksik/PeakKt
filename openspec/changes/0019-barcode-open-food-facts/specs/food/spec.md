# Spec delta: food

## Purpose

Barcodes and Open Food Facts in Add food: scanning or typing a barcode, the Open Food Facts
products sold in Croatia and its neighbours available without internet, Open Food Facts
online for anything missing, foods from both sources in one search, and remembering a
barcode for a food the person picks.

Test data: the offline Open Food Facts product 3850108031454 "Skyr natur" (brand "z bregov",
62 kcal, 11 g protein, 4 g carbs, 0.2 g fat per 100 g, `app/src/main/assets/foods/`), the
barcode 3850999000010, which Open Food Facts doesn't know (checked 2026-12-19), the USDA
chicken of change 0016 (2646170), and the targets of `.maestro/_peak/start-on-nutrition.yaml`:
Training 4 / 5 / 5 blocks at 25 / 30 / 10 g per block, 1670 kcal.

## ADDED Requirements

### Requirement: Barcodes find products

A barcode button in Add food's search field SHALL open Google's code scanner without asking
for the camera permission, and typing a barcode in the field (8 to 14 digits with a valid check digit) SHALL do the same lookup.
Peak SHALL look a barcode up in this order: a barcode the person linked to a food, a product
logged before, the offline Open Food Facts products, then Open Food Facts online. A found
product SHALL open the selected food sheet.

#### Scenario: A barcode from a Croatian shop is found without internet

- **GIVEN** Nutrition today on a Training day in Blocks, and the emulator in airplane mode
- **WHEN** the user opens Add food and types 3850108031454
- **THEN** the selected food sheet opens on "Skyr natur" with "z bregov · Open Food Facts ·
  per 100 g: 62 kcal · 11 g P · 4 g C · 0 g F" and "1 P = 227 g"
- **AND** after "1 P · 227 g" and "Add to today", Nutrition today shows "Added: Skyr natur ·
  227 g", Protein "1 / 4" and "141 / 1670 kcal · 25 g protein"
- **VERIFY** flow `.maestro/food/barcode-offline.yaml`

#### Scenario: The scan button opens Google's scanner without a permission prompt

- **GIVEN** Add food is open on a phone with Google Play services
- **WHEN** the user taps the barcode button and points the camera at a product's barcode
- **THEN** Google's scanner opens with no permission prompt, and after reading the code Add
  food looks it up as if it had been typed
- **AND** Peak's merged manifest has no CAMERA permission
- **VERIFY** manual (an emulator has no barcode to point at; the manifest check is in
  `tasks.md`, the hand-over from scanner to lookup in `AddFoodViewModelTest`)

#### Scenario: An unknown barcode is linked to a picked food and found next time

- **GIVEN** Add food is open, online
- **WHEN** the user types 3850999000010
- **THEN** it shows "No product for 3850999000010" and "Pick a food for this barcode"
- **AND** after tapping that, searching "chicken breast raw", picking "Chicken, breast,
  boneless, skinless, raw" and adding 100 g, typing 3850999000010 again opens the sheet on
  "Chicken, breast, boneless, skinless, raw"
- **VERIFY** flow `.maestro/food/barcode-link.yaml`

#### Scenario: Without internet an unknown barcode says offline, not "not found"

- **GIVEN** the emulator in airplane mode and Add food open
- **WHEN** the user types 3850999000010
- **THEN** it shows "You're offline. Foods on this phone still work." with Retry, and not
  "No product for 3850999000010"
- **AND** after turning airplane mode off and tapping Retry, it shows "No product for
  3850999000010"
- **VERIFY** flow `.maestro/food/barcode-offline-unknown.yaml`

#### Scenario: Online lookups follow Open Food Facts' terms

- **GIVEN** a barcode in neither the phone's foods nor the offline products
- **WHEN** Peak looks it up online
- **THEN** it sends `User-Agent: Peak/<version> (Android; <contact>)`, reads the product's
  name, brand and kcal, protein, carbs and fat per 100 g, and treats a missing value as not
  found
- **AND** it sends no more than 100 product reads and 10 searches in a minute
- **VERIFY** manual (checked by the unit test `OpenFoodFactsClientTest` with a fake network:
  a flow can't see request headers)

### Requirement: Search covers USDA and Open Food Facts

Search SHALL list USDA foods and Open Food Facts products together, generic USDA foods first,
then Open Food Facts products, then USDA brand and restaurant entries, each row showing its
source. Source chips SHALL filter All, USDA and Open Food Facts. For typed words, "Search Open
Food Facts online" at the end of the results SHALL fetch matching products online. The footer
SHALL read "Data: USDA FoodData Central · Open Food Facts (ODbL)".

#### Scenario: Products and foods with their sources, and the source chips

- **GIVEN** Add food is open
- **WHEN** the user types "skyr natur"
- **THEN** "Skyr natur" shows with "z bregov · Open Food Facts" and "62 kcal · 11 g P · 4 g C
  · 0 g F per 100 g"
- **AND** with the chip "USDA" it is gone and "No results for “skyr natur”" shows, and with
  "Open Food Facts" it is back
- **AND** the footer reads "Data: USDA FoodData Central · Open Food Facts (ODbL)"
- **VERIFY** flow `.maestro/food/source-chips.yaml`

#### Scenario: Searching Open Food Facts online

- **GIVEN** Add food is open, online, with a word typed
- **WHEN** the user taps "Search Open Food Facts online" at the end of the results
- **THEN** up to 20 matching products show under "Online", labelled "Open Food Facts"
- **AND** offline, the same tap shows "You're offline. Foods on this phone still work." with
  Retry
- **VERIFY** manual (the online results change daily; parsing and the offline state are
  checked by `OpenFoodFactsClientTest` and `AddFoodViewModelTest`)

### Requirement: Offline products update without an app release

The offline Open Food Facts products SHALL update through the food list files of change 0016:
a newer version on the food list server SHALL be downloaded and used, and without an address
or on failure Peak SHALL keep what it has.

#### Scenario: A newer product list replaces the bundled one

- **GIVEN** the bundled products at version 1 and a server manifest offering products
  version 2
- **WHEN** Peak starts
- **THEN** it downloads the products file only, and search finds version 2's products
- **VERIFY** manual (checked by the unit test `FoodCatalogUpdaterTest` with a fake server)
