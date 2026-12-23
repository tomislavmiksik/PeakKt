# food Specification

## Purpose

The foods Peak knows and the Add food screen: the built-in USDA foods that work without
internet, searching them in English and Croatian, choosing grams on the selected food
sheet, and adding a food with its kcal to today's log.

Test data for every scenario: the built-in USDA Foundation food 2646170 "Chicken, breast,
boneless, skinless, raw" (Croatian "Pileća prsa, bez kosti i kože, sirova") at 112 kcal,
22.5 g protein, 0 g carbs and 1.93 g fat per 100 g (`app/src/main/assets/foods/`), and the
targets of `.maestro/_peak/start-on-nutrition.yaml`: Training 4 / 5 / 5 blocks at
25 / 30 / 10 g per block, 1670 kcal.

## Requirements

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
its protein, carb and fat grams to today, or to the day Nutrition shows when opened from it,
return to Nutrition and show "Added: <name> · <grams> g" with Undo, which removes that entry.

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

#### Scenario: Adding a food to a past day

- **GIVEN** a Training day in Blocks with nothing logged, Nutrition on yesterday
- **WHEN** the user opens Add food, picks "Chicken, breast, boneless, skinless, raw", taps
  "2 P · 222 g" and the button, which reads "Add to" and yesterday's short date
- **THEN** Nutrition still shows "Yesterday", with the snackbar "Added: Chicken, breast,
  boneless, skinless, raw · 222 g", Protein "2 / 4", and the food with "222 g" in
  the logged card
- **AND WHEN** they go to today, Protein shows "0 / 4" and the logged card "Nothing logged yet"
- **VERIFY** flow `.maestro/food/add-to-past-day.yaml`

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

### Requirement: Search as you type

Add food SHALL search on every change of the typed text, without waiting for typing to
pause, and SHALL show the results of the latest text: a search for older text that finishes
later SHALL never replace them.

#### Scenario: The list follows the latest text at once

- **GIVEN** Add food is open, in English
- **WHEN** the user types "chicken breast raw", clears the field and types "bananas raw"
- **THEN** the list shows "Bananas, ripe and slightly ripe, raw" and not "Chicken, breast,
  boneless, skinless, raw"
- **AND** an older search finishing after a newer one never replaces the newer list (checked
  by the unit test `AddFoodViewModelTest` with a search that answers late: a flow can't time
  two searches)
- **VERIFY** flow `.maestro/food/search-instant.yaml`

### Requirement: Product photo on the food sheet

The food sheet SHALL show the product's photo beside its name for an Open Food Facts product
that has one, and SHALL look as it does without a photo for USDA and own foods, products
without a photo, when offline, and when the photo fails to load.

#### Scenario: An Open Food Facts product shows its photo

- **GIVEN** Add food is open, online
- **WHEN** the user types "skyr natur" and taps "Skyr natur" (z bregov, barcode
  3850108031454, a product with a photo on Open Food Facts)
- **THEN** the sheet shows the product's photo beside "Skyr natur"
- **VERIFY** flow `.maestro/food/sheet-photo.yaml` (needs the emulator online)

#### Scenario: Offline, and for USDA foods, the sheet has no photo

- **GIVEN** the emulator in airplane mode and Add food open
- **WHEN** the user types 3850108031454
- **THEN** the sheet opens on "Skyr natur" with its values and no photo
- **AND** after closing it and picking "Chicken, breast, boneless, skinless, raw", that sheet
  has no photo either
- **VERIFY** flow `.maestro/food/sheet-photo-offline.yaml`

### Requirement: Add food's chips and keyboard

Add food's source chips SHALL have the theme's spacing around their labels, and with the
keyboard up Add food's content SHALL end right on top of the keyboard, without the bottom
bar's height between them.

#### Scenario: The list sits on the keyboard

- **GIVEN** Add food is open with the keyboard up, in English
- **WHEN** the user types "chicken"
- **THEN** the list's last visible row ends at the keyboard's top edge, with no empty band
  between them
- **VERIFY** manual (a flow can't measure positions: `.maestro/food/keyboard-gap.yaml` takes
  the screenshot the report judges)

#### Scenario: The source chips have room around their labels

- **GIVEN** Add food is open
- **WHEN** the user looks at the chips All, USDA and Open Food Facts
- **THEN** each label has 16 dp of chip on either side, the same as the screen's edge
  spacing
- **VERIFY** manual (a flow can't measure padding: the previews and the screenshot of
  `.maestro/food/keyboard-gap.yaml` show it)

### Requirement: Add food's corners

Add food's source chips and the food sheet's block shortcut chips SHALL be pills with fully
rounded ends, and Add food's notice cards SHALL use the theme's `large` corners (16 dp).

#### Scenario: Chips are pills and notices have large corners

- **GIVEN** Add food open with the emulator in airplane mode, in Blocks
- **WHEN** the user types 3850999000010, then clears it, types "chicken breast raw" and picks
  "Chicken, breast, boneless, skinless, raw"
- **THEN** the offline notice has 16 dp corners, the chips All, USDA and Open Food Facts have
  fully rounded ends, and so do the sheet's "½ P", "1 P" and "2 P" shortcuts
- **VERIFY** manual (a flow can't read shapes: `.maestro/food/corners.yaml` takes the
  screenshots the report judges, alongside the previews)

### Requirement: Picking a food for a meal

Opened from the meal editor, Add food SHALL offer the same search, barcodes and grams, and its button
SHALL add the food to the meal being edited instead of logging it.

#### Scenario: Add to meal goes back to the editor

- **GIVEN** the meal editor open with the name "Chicken lunch" typed
- **WHEN** the user taps Add food, picks chicken breast, types 200 g and taps "Add to meal"
- **THEN** the editor is back with the name still there, and the food with "200 g" and "1.8 P · 0.4 F"
- **VERIFY** flow `.maestro/nutrition/meals-create.yaml`
