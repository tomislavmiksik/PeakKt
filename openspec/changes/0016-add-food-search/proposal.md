# 0016 Add food: built-in USDA foods, search and grams

Ticket: [ticket.md](ticket.md)
Status: draft

## Why

Nutrition today can only add whole and half blocks with buttons. People eat foods, not
blocks: they want to find "chicken breast", say how many grams they ate, and have Peak work
out the blocks (or grams and kcal). That needs a food list that works without internet from
the first launch (TOM-99) and the Add food screen to log from it (TOM-116).

## What Changes

- Peak ships with about 200 common foods from USDA FoodData Central (Foundation and SR
  Legacy, public domain), with kcal, protein, carbs and fat per 100 g. They are on the phone
  from the first launch and after an update, and work without internet.
- Add food replaces the "Coming soon" placeholder. It opens from Nutrition today's Add food
  button, Logged today's "Log first meal" and Home's "Log first meal" (all three already
  lead to the placeholder).
- **Search:** one field; results update as the person types, matching any part of the name,
  ignoring case and Croatian accents ("pileca" finds "Pileća"). Each result shows its name,
  kcal and macros per 100 g, and its block size ("1 P = 111 g", for the macro it is richest
  in). Before anything is typed, the list shows all foods A–Z.
- **No results:** "No results for “xyzzy”" with a hint to try a simpler word. No Add by hand
  or Scan barcode buttons yet (those features don't exist; see the decisions).
- **Selected food** (a sheet over the list, as the canvas' "sheet" layout): name, source and
  per-100 g values, the "1 P = 111 g" chip, a grams field with − and + (10 g steps,
  1 to 2000 g), shortcuts ½, 1 and 2 blocks of the food's main macro, a preview of the
  kcal and each macro in grams and blocks, the note "Saved exactly in grams, so past days
  stay right if you change block size.", and the Add button.
- **Adding** logs the food's exact grams and its protein, carb and fat grams to today, goes
  back to Nutrition today, and shows "Added: Chicken breast, raw · 222 g" with Undo. Today's
  rows, the kcal estimate, Home's card and Logged today include it. Logged today lists each
  food on its own row (name, grams, time, and its blocks or grams by the Tracking choice),
  under or above the "Added with buttons" row by time.
- **Calories and macros:** the screen shows grams and kcal only: no "1 P = …" chip and no
  block shortcuts (see the decisions).
- A footer "Data: USDA FoodData Central" on the search screen.

## Out of Scope

- The Food API and live search (TOM-106), Open Food Facts and barcodes (TOM-103), custom
  foods and the "Add by hand" form (design gap, TOM-119), saved meals (TOM-117), favourites.
- Source chips (All, Mine, USDA, Open Food Facts) and the offline banner: with only built-in
  foods there is one source and nothing goes online (see the decisions).
- Editing a logged food's grams (the canvas' Edit log entry sheet, TOM-119).
- The Data sources and licenses screen (TOM-139); this change adds only the footer line.

## Capabilities

### New Capabilities

- `food`: the built-in food list, Add food's search, the selected food sheet and adding a
  food to today.

### Modified Capabilities

- `nutrition`: Logged today lists added foods; adding a food changes today's totals like
  the buttons do (the existing requirements are unchanged; one requirement is added).
- `local-data`: the database moves from version 7 to 8 (new columns on `food`) and fills the
  built-in foods.

## Impact

- Screens: new Add food screen and Selected food sheet; Nutrition today's Logged today card
  and snackbar; navigation from Nutrition today and Home.
- API: none.
- Data on the device: about 200 rows in the existing `food` table (source USDA), plus new
  nullable columns (Croatian name, a normalised search text, category) in database
  version 8, an automatic migration. A bundled asset of about 60 to 100 KB. Food log entries
  use the existing `block_log` columns (`foodId`, `foodGrams`); no change there. Cleared
  with the app's data; the built-in foods come back on the next open.
- Permissions, libraries and services: none. No new dependency (Room and Kotlin
  serialization are already in the project). Google Play's Data safety form doesn't change:
  nothing leaves the phone.
- Licence: FoodData Central is public domain (CC0 1.0); USDA asks for the citation
  "U.S. Department of Agriculture, Agricultural Research Service. FoodData Central, 2019.
  fdc.nal.usda.gov." It goes in the footer (short form) and in `tools/usda/README.md`
  (full form), and later on TOM-139's screen.

## Decisions

### 1. How the built-in foods get into the database

- Options: A. a bundled JSON file in `assets/` and a small seeder that writes the foods into
  Room the first time foods are read, keyed by `fdcId`, with a dataset version so a later
  app update can add or correct foods; B. a prepopulated SQLite file opened with Room's
  `createFromAsset`; C. the rows written as SQL inside the 7 → 8 migration.
- Recommended: A, because it works the same for fresh installs, phones updating from
  version 7, and after `clearState`; a corrected dataset is just a new file. B only applies
  when the database is first created, so existing installs would never get the foods, and
  the file must match the schema exactly at every version. C needs a second copy for fresh
  installs and puts 200 rows of SQL in code.
- Means: database version 8 (an automatic migration adding nullable columns to `food`) and
  a migration test. No FTS4 table: 200 rows search in well under a millisecond with a plain
  match on a normalised column; FTS can come with TOM-106 when the cache grows. The list
  comes from a Python script in `tools/usda/` (run by hand, not at build time) that reads
  USDA's bulk CSV download and a hand-picked list of `fdcId`s; the generated JSON is
  committed, so builds need no network. The Progress change (0017) may also raise the
  database version; whichever merges second renumbers to 9.
- Decided: open

### 2. How many foods, and which

- Options: A. about 200 generic foods across meat and poultry, fish, eggs and dairy, grains,
  bread and pasta, legumes, vegetables, fruit, nuts and seeds, oils and fats, and a few
  drinks and sweets, including what Croatian kitchens use that USDA has (sauerkraut,
  polenta, prosciutto, sardines, mackerel, cottage cheese, buckwheat, barley); B. about 100,
  the most common only; C. about 400 for broader coverage.
- Recommended: A, with the list (name, category, fdcId) committed in the change for you to
  skim before the asset is built. Dishes USDA doesn't have (ćevapi, ajvar, burek, sarma)
  wait for Open Food Facts or custom foods.
- Means: the asset stays under 100 KB either way. Each food is raw unless it is usually
  eaten cooked (rice and pasta come as both dry and cooked).
- Decided: open

### 3. Croatian names

- Options: A. every food gets a short Croatian name ("Pileća prsa, sirova"), written by me
  and reviewed by you; the app shows the name in its language, and search matches both
  languages; B. English names only, with Croatian search words for about 100 common foods
  (the ticket's original plan: "piletina" finds "Chicken breast, raw"); C. English only.
- Recommended: A, because the app is already in Croatian (TOM-138) and a Croatian screen
  with "Chicken, broilers or fryers, breast, meat only, raw" reads badly. I also shorten
  the English names ("Chicken breast, raw"); USDA's full name and `fdcId` stay in the asset.
- Means: about an hour of your review of 200 names. A few search words per food can be added
  in either option (for example "piletina").
- Decided: open

### 4. What adding a food puts into today's tracking

- Options: A. one log entry with the food's exact grams and its protein, carb and fat grams;
  blocks and kcal are worked out from those grams as for the buttons, so the kcal estimate
  stays "~" (macros plus the hidden share); B. as A, and also store the food's own USDA kcal
  on the entry so the kcal line uses it for food entries (a new `block_log` column); C.
  round the food to whole or half blocks.
- Recommended: A, because it is what the app already stores (TOM-98) and switching Tracking
  never changes what was logged. The sheet still shows the food's USDA kcal ("222 g is
  266 kcal"); the day's estimate can differ by a few percent (290 there). B can come later
  without losing data, since the food link and grams are kept.
- Means: no change to `block_log`. C loses precision and contradicts "Saved exactly in
  grams".
- Decided: open

### 5. "Add to <meal>"

- Options: A. no meals: the button says "Add to today", and Logged today lists foods by
  time; B. meal slots (Breakfast, Lunch, Dinner, Snack), picked by the time of day and
  changeable, stored on each entry (a new column), with Logged today grouped by meal.
- Recommended: A, because nothing else in the app has meals yet, and the canvas' meal rows
  in Logged today are saved meals (TOM-117). Meal slots can be added with saved meals.
- Means: B adds a column, a picker and two or three scenarios.
- Decided: open

### 6. Sources, barcode, offline and "Add by hand"

- Options: A. leave them out until they exist: no source chips, no barcode button, no
  offline banner or skeleton, and No results shows only the hint; B. show the chips and
  buttons disabled with "Coming soon".
- Recommended: A, because with built-in foods only there is one source, nothing goes
  online (so there is no offline state to show), and disabled controls invite taps that do
  nothing. TOM-106 adds the chips, the offline banner and Retry; TOM-103 the barcode
  button; the custom food form "Add by hand".
- Means: the ticket's "sources" and "offline" parts move to TOM-106; I'd note that on the
  ticket when it closes.
- Decided: open

### 7. Removing a logged food after the snackbar has gone

- Options: A. Undo only for now; the Edit log entry sheet (TOM-119) adds changing and
  removing later; B. a Remove action on each food row in Logged today now (an icon button
  with Undo), one more scenario.
- Recommended: B, because otherwise a wrong food stays in the day with no way out once
  the snackbar is gone.
- Means: B adds an icon button per food row and one flow.
- Decided: open

### 8. Add food in Calories and macros

- Options: A. no block chip or block shortcuts; the preview shows kcal and grams only;
  B. keep the block shortcuts in both modes; C. replace them with gram shortcuts (50, 100,
  200 g).
- Recommended: A, as Calories and macros hides blocks everywhere else (TOM-137).
- Means: C adds three buttons that the stepper and field already cover.
- Decided: open

## Assumptions

- The selected food opens with 100 g. The grams field takes whole grams from 1 to 2000;
  − and + change it by 10 g (− disabled at 10 g or less, + at 1990 g or more); outside the
  range, or empty, Add is disabled and the field says "1 to 2000 g" in the error colour
  (input that blocks going on).
- Block shortcuts use the macro with the most blocks per 100 g at the day's block sizes
  (protein for chicken, carbs for rice). For a food with almost none of any macro (water,
  black coffee) there are no shortcuts and no chip.
- Grams and macros on the sheet show as whole grams, rounded half up; blocks with
  `BlockFormat` ("2", "1½", "0.6"), as elsewhere.
- Search: case- and accent-insensitive, any part of the name in either language; names
  that start with the text come first, then A–Z. Results update as the person types, with
  no search button.
- The list loads from the phone in under a frame, so there is no loading skeleton; a
  failure to read the database shows an error with Retry (never an empty list).
- Back from the sheet closes it; Back from Add food returns where it was opened.
- The footer reads "Data: USDA FoodData Central" (Croatian: "Podaci: USDA FoodData
  Central").
- Strings in English and Croatian (`values-hr`), as every screen now has.

## Open Questions

- The database version: if the Progress change (0017) also needs version 8, the one that
  merges second takes 9. No action needed now.
