# Ticket

Source: Linear TOM-116 (https://linear.app/tomislav/issue/TOM-116/ui-add-food-search-sources-grams-stepper-offline-and-no-results)
and TOM-99 (https://linear.app/tomislav/issue/TOM-99/usda-seed-200-most-common-foods-as-an-offline-room-asset),
carried together in one change as Tomislav asked in chat, 2026-12-19: "TOM-99 about 200 USDA
foods as an offline Room asset, and TOM-116 Add food (search, grams stepper, offline and
no-results states). Built-in foods only; a remote source (TOM-106) plugs in later."

## TOM-116: UI: Add food (search, sources, grams stepper, offline and no results)

Design: canvas pages "Nutrition" (Add food, Search · no results), "Nutrition · features" (Search, Selected food, Results) and "States and dialogs" (Search · offline).

## Components

* **Search:** field with barcode button, source chips (All, Mine, USDA, Open Food Facts).
* **Selected food:** name, source and per-100 g macros, "1 P = x g" chip, grams stepper (±10 g), ½/1/2 block shortcuts, block equivalent preview, exact grams saved, Add to <meal>.
* **Results:** other matches with block size. States: default, offline (banner + Retry, saved foods only, skeleton for live search), noResults (illustration "searching", Add by hand, Scan barcode).
* Data attribution footer.

## Flow

Add to <meal> → back to Nutrition today with Undo snackbar. Barcode scanner and custom food form are design gaps.

## TOM-99: USDA seed: ~200 most common foods as an offline Room asset

> [!NOTE]
> **Change:** foods are fetched on demand through the Food API (TOM-106) and updated over time. This issue is now only the **offline seed**: \~200 most common foods the app has from the first second, without internet. The rest of the text below is the original plan; the script, FTS and Croatian aliases still apply, but to a smaller set.

**What we take**

* **Foundation** + **SR Legacy**: \~8–9 thousand generic foods (raw and cooked meat, fish, grains, fruit, vegetables, dairy…)
* **Not** Branded Foods (\~2M US products): useless for Croatia, and too big. Open Food Facts covers brands (TOM-103).

**How**

- [ ] Get the bulk download (CSV or JSON) from the FDC download page
- [ ] Build-time script (Gradle task or Python in `tools/`) that keeps only energy (kcal), protein, carbs and fat per 100 g, plus name, category and `fdcId`
- [ ] Write to SQLite matching the `Food` entity (TOM-98), stored in `app/src/main/assets/` (target \~1 MB)
- [ ] FTS4 table for fast name search
- [ ] Optional: Croatian aliases for the \~100 most common foods ("piletina" → "Chicken, broiler, breast, raw")
- [ ] Add the attribution "Data: USDA FoodData Central" in the app (CC0, but USDA asks for it)

**When a backend would be needed:** sync across devices, multiple users with accounts, or shared custom foods. None of that for the MVP.
