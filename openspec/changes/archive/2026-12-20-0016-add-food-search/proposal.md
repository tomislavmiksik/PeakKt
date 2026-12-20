# 0016 Add food: USDA foods, search, grams and stored kcal

Ticket: [ticket.md](ticket.md)
Status: agreed (Tomislav, 2026-12-19; F9 and F10 built with the recommendation, see there)

## Why

Nutrition today can only add whole and half blocks with buttons. People eat foods, not
blocks: they want to find "chicken breast", say how many grams they ate, and see the kcal
and macros they have eaten and what is left for the day. That needs a food list that works
without internet from the first launch (TOM-99), the Add food screen to log from it
(TOM-116), and kcal stored on every log entry.

## What Changes

- **Foods:** Peak ships every generic food from USDA FoodData Central, SR Legacy (final
  release, April 2018) and Foundation (October 2026): 8,202 foods with kcal, protein, carbs
  and fat per 100 g, one JSON keyed by `fdcId`. Branded Foods are left out (US products only,
  about 2 GB). The foods are in Room from the first launch and after an update, and work
  without internet.
- **Croatian names** come from a separate translation linked by `fdcId` (so a new USDA
  release keeps them). Agents draft them, Tomislav reviews them; a food without a Croatian
  name shows its English USDA name. 409 drafted so far (every Foundation food).
- **Add food** replaces the "Coming soon" placeholder. It opens from Nutrition today's Add
  food button, Logged today's "Log first meal" and Home's "Log first meal".
- **Search:** one field; results update as the person types. Every typed word matches the
  start of a word in the English or Croatian name, in any order, ignoring case and accents
  ("pileca prsa" finds "Pileća prsa, …"; "raw breast chicken" finds "Chicken, breast, …").
  Generic foods come before restaurant and US brand entries (F9). With nothing typed, all
  foods show A–Z. The list is paged (Paging 3), so 8,000 rows scroll smoothly.
- **No results:** "No results for “xyzzy”" with a hint to try a simpler word.
- **Selected food sheet:** name, source and per-100 g values, the "1 P = 111 g" chip, a grams
  field with − and + (10 g steps, 1 to 2000 g), shortcuts ½, 1 and 2 blocks of the food's
  main macro, a preview of the kcal and each macro, the note "Saved exactly in grams, so past
  days stay right if you change block size.", and "Add to today" (no meals, F5).
- **kcal is stored (F4):** every log entry stores its kcal with its protein, carb and fat
  grams. A food entry stores the food's USDA kcal × grams. A button entry (−, +½, +1) has no
  food, so it stores 4 / 4 / 9 kcal per gram of protein, carbs and fat plus the same hidden
  share the day's target uses (F10). The day's kcal is the sum of stored kcal, shown against
  the day's target without "~" ("249 / 1670 kcal"), with "1421 kcal to go" in Calories and
  macros. The target itself is unchanged and stays behind its current source (change 0018,
  TOM-121, may change how it is computed).
- **Updates without a release (F1):** at start Peak checks a versioned food list (and
  Croatian names) at an address set per build flavour, and downloads what is newer. The
  address isn't decided yet, so the check is off while it is empty.
- **Backups:** the catalogue lives in its own database file, left out of Android's backup
  (25 MB limit) and device transfer, and filled again from the bundled or downloaded list
  when missing. A food the person logs is copied into Peak's own database, which is backed
  up with the logs.
- **Adding** logs the exact grams, kcal and macros to today, goes back to where Add food was
  opened, and shows "Added: <name> · 222 g" with Undo.
- **Logged today** lists each food on its own row (name, grams, time, and its blocks or grams
  by the Tracking choice), with a Remove icon button and Undo in the snackbar (F7).
- A footer "Data: USDA FoodData Central" on the search screen.

## Out of Scope

- Pending F6, proposed as change 0019: the barcode scanner, Open Food Facts, the remote
  source (TOM-106), source chips and the offline state (banner, Retry, skeleton).
- Custom foods and the "Add by hand" form (TOM-119), saved meals (TOM-117), meals (F5),
  favourites, editing a logged food's grams (Edit log entry sheet, TOM-119).
- How the day's kcal target is computed (TOM-121, change 0018).
- The Data sources and licenses screen (TOM-139); this change adds only the footer line.

## Capabilities

### New Capabilities

- `food`: the built-in food list, Add food's search, the selected food sheet and adding a
  food to today.

### Modified Capabilities

- `nutrition`: entries store kcal; the day's kcal is stored kcal, not an estimate (Blocks
  today, Switching today's day type, Macros today, Quick log in grams, Home shows today's
  grams: the "~" values change); Logged today lists foods with Remove.
- `regimen`: Block size's scenario shows the day's kcal without "~" (92 instead of ~90).
- `local-data`: database version 9 (kcal on entries, food columns, search index), filled
  with the built-in foods.

## Impact

- Screens: new Add food screen and Selected food sheet; Nutrition today's kcal line, Logged
  today and snackbar; Home's card kcal line; navigation from Nutrition today and Home.
- API: when the build's `food.catalog.url` is set, a GET of `<url>/manifest.json` at start
  and of the files it names (no personal data; the INTERNET permission is already declared).
  Empty for every flavour until the Cloudflare location is decided.
- Data on the device: `peak_database` version 9: `block_log` gains `kcal` (filled for
  existing rows by the migration: from the food when it has one, else 4 / 4 / 9 plus the
  hidden share), `food` gains a nullable `nameHr`; logged USDA foods are copied into `food`.
  A new database file `peak_food_catalog` holds the 8,202 built-in foods with an FTS4 search
  table (about 3 MB), left out of backups and refilled when missing. Downloaded lists (F1)
  go in `files/food-catalog/`, also left out of backups. Cleared with the app's data; the
  catalogue comes back on the next start.
- App size: the two JSON assets are 1.75 MB, about 0.3 MB compressed in the APK.
- Permissions: none. Libraries: `androidx.paging` (runtime and Compose) and `room-paging`,
  androidx, no native code, no permissions or manifest entries (decided by Tomislav,
  2026-12-19). Google Play's Data safety form doesn't change: nothing leaves the phone.
- Licence: FoodData Central is public domain (CC0 1.0); USDA asks for the citation in
  `tools/usda/README.md`. The footer shows the short form; TOM-139 shows the full one.

## Decisions

### F1. How the food list gets updated

- Options: A. bundled JSON only: new foods or names come with an app update; B. Firebase
  Remote Config: the app pulls a new list at start; C. a static JSON (a manifest plus
  files) on Cloudflare, checked at start, with the bundled JSON as the offline seed.
- Recommended: C. B doesn't fit: a Remote Config template is limited to 1 MB in total and
  the list is 1.75 MB, so it could only carry a version and a URL, which is C plus a
  Firebase SDK and a Data safety entry.
- Means: a download, a version check, no SDK. Hosting on Cloudflare (free tier).
- Decided: C, the bundled JSON with a dataset version seeded into Room, and at start a check
  of a versioned foods JSON (and the Croatian names) on Cloudflare, downloaded when newer.
  The location isn't decided (something like https://peak.coralforge.dev/foods/), so the
  address is a per-flavour setting (`food.catalog.url` in `application.properties`, as
  `BuildConfig.FOOD_CATALOG_URL`), off while empty, unit-tested with a fake. No Firebase
  (Tomislav, 2026-12-19). Backups: the catalogue is a separate database file excluded from
  backup, and logged foods are copied into the backed-up database (Tomislav asked to keep the
  catalogue out of the 25 MB Auto Backup; the way is the agent's, in design.md).

### F2. How many foods

- Decided: every SR Legacy and Foundation food, one JSON keyed by `fdcId`; Branded left out
  (Tomislav, 2026-12-19). 8,202 foods: 7,793 SR Legacy and 409 Foundation; 15 entries without
  any macro were skipped. 202 SR Legacy foods were re-analysed in Foundation and point to the
  newer row (`replacedBy`); search hides the older one.

### F3. Croatian names

- Decided: a separate translation linked by `fdcId`, drafted by agents, reviewed and
  corrected by Tomislav; missing names fall back to English (Tomislav, 2026-12-19). English
  names stay USDA's own. `tools/usda/names-hr.csv` has 409 drafts (all Foundation foods);
  the SR Legacy names are drafted in batches during the build, generic foods first.

### F4. kcal on log entries

- Decided: store kcal on every entry, alongside protein, carb and fat grams; Tracking
  compares stored kcal eaten with the day's target and shows what's left (Tomislav,
  2026-12-19). See F10 for entries without a food.

### F5. Meals

- Decided: no meals for now; the button says "Add to today" (Tomislav, 2026-12-19).

### F6. Barcode, Open Food Facts and the offline state

- Options: A. now, in change 0019 right after this one: a barcode button with the Google
  code scanner (Play services, no camera permission) or CameraX with ML Kit (camera
  permission), Open Food Facts lookups, the source chips and the offline state; B. later,
  with TOM-106.
- Recommended: A as change 0019, with the Google code scanner, so 0016 stays one review.
- Means: Open Food Facts is ODbL (attribution and share-alike for the data); a lookup sends
  the barcode to openfoodfacts.org, which goes on the Data safety form.
- Decided: A, in its own change 0019 after this one: Google's code scanner with no CAMERA
  permission, Open Food Facts lookups (own User-Agent, its rate limits, ODbL attribution),
  a USDA search when a barcode isn't found with the barcode remembered on the device, USDA
  and Open Food Facts results labelled by source (the source chips), and an offline state
  when Open Food Facts can't be reached (Tomislav, 2026-12-19).

### F7. Removing a logged food

- Decided: a single Remove icon button per food row, plus Undo in the snackbar (Tomislav,
  2026-12-19).

### F8. Add food in Calories and macros

The person can set Tracking to "Calories and macros" (TOM-137), and then Peak hides blocks
everywhere. The question is what the selected food sheet shows in that mode.

- Options: A. no "1 P = 111 g" chip and no ½ / 1 / 2 block shortcuts; the preview shows kcal
  and grams only ("200 g is 224 kcal", "Protein 45 g"); B. keep the block chip and shortcuts
  in both modes; C. replace the block shortcuts with gram shortcuts (50, 100, 200 g).
- Recommended: A, so Calories and macros never shows blocks.
- Means: C adds three buttons that the stepper and field already cover.
- Decided: A, grams and kcal only (Tomislav, 2026-12-19)

### F9. Restaurant and US brand entries (new)

SR Legacy includes 1,189 restaurant and brand entries such as "KFC, Fried Chicken, …",
"APPLEBEE'S, …" and "Yogurt, Greek, …, CHOBANI".

- Options: A. keep them, listed after generic foods in search and in the A–Z list; B. hide
  them unless the search names the brand; C. leave them out of the asset.
- Recommended: A, because they are real data some people look for, and ranking keeps them
  out of the way. They are marked by category (Fast Foods, Restaurant Foods) and by brand
  names in capitals.
- Decided: open (built with A, the agent's recommendation; Tomislav answered everything
  around it without objecting. Changing to B or C changes ranking only)

### F10. kcal for button entries (new)

The −, +½ and +1 buttons log grams of one macro without a food.

- Options: A. 4 / 4 / 9 kcal per gram of protein, carbs and fat, plus the 15 % hidden share
  the day's target already adds for the other food in a block (+1 protein = 115 kcal); B.
  4 / 4 / 9 only (+1 protein = 100 kcal).
- Recommended: A, so a day logged with buttons to exactly its blocks reaches exactly its kcal
  target. If TOM-121 changes the target's formula, button kcal should follow it.
- Means: the existing scenarios' kcal change from "~180" to "184" (A) or "160" (B); existing
  entries are filled the same way by the migration.
- Decided: open (built with A, the agent's recommendation; switching to B changes one
  constant and the scenarios' kcal numbers)

## Assumptions

- The selected food opens with 100 g. The grams field takes whole grams from 1 to 2000;
  − and + change it by 10 g (− disabled at 10 g or less, + at 1990 g or more); outside the
  range, or empty, Add is disabled and the field says "1 to 2000 g" in the error colour
  (input that blocks going on).
- Block shortcuts use the macro with the most blocks per 100 g at the day's block sizes. A
  food with almost none of any macro (water, black coffee) has no shortcuts and no chip.
- kcal shows as whole kcal, rounded half up; stored kcal keeps decimals. Grams show as whole
  grams; blocks with `BlockFormat` ("2", "1½", "0.4").
- Search uses an FTS4 table over normalised names (lower case, accents removed, "đ" as
  "d"), each typed word as a prefix: about 0.05 ms per query on a laptop for 8,000 rows,
  against about 1 ms for a plain LIKE, which also misses words in another order.
- Ranking: generic before restaurant and brand entries, Foundation before SR Legacy, then
  A–Z by the shown name.
- The list loads from the phone; the first page arrives within a frame, so there is no
  loading skeleton. A database error shows a message with Retry, never an empty list.
- The first seeding writes 8,202 rows in one transaction (about a second on a mid-range
  phone), in the background at app start; Add food waits for it if opened before it ends.
- After Add, Peak returns where Add food was opened. The "Added" snackbar with Undo shows on
  Nutrition today; opened from Home, Add returns to Home and its card shows the new values
  (Home has no Undo snackbar).
- Back from the sheet closes it; Back from Add food returns where it was opened, and so does
  Add.
- Strings in English and Croatian (`values-hr`).

## Open Questions

- The database version: settled. Change 0018 (TOM-121) merged first with version 8, so this
  change takes 9 (2026-12-20).
