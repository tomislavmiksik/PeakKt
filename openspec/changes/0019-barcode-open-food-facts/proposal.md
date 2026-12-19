# 0019 Barcodes and Open Food Facts

Ticket: [ticket.md](ticket.md)
Status: agreed (Tomislav, 2026-12-19, decisions F6 of change 0016 and the offline subset;
O5 and O6 below built with the recommendation and still open)

## Why

USDA has generic foods and US brands, not what people in Croatia buy: Dukat milk, Lidl
pudding, local cereals. Open Food Facts has those, with barcodes. Scanning the barcode on the
pack is the fastest way to log a packaged food, and it has to work in a shop with poor signal.

## What Changes

- **Scan:** a barcode button in Add food's search field opens Google's code scanner (Google
  Play services). It reads EAN-13, EAN-8, UPC-A and UPC-E. Peak gets only the number: no
  camera permission, no permission prompt, nothing for Play's permission declarations.
  Typing or pasting a barcode (8 to 14 digits) in the search field does the same lookup.
- **Offline Open Food Facts:** Peak ships the Open Food Facts products sold in Croatia,
  Slovenia, Bosnia and Herzegovina, Serbia and Montenegro (the same shops and brands) that
  have a name and kcal, protein, carbs and fat per 100 g: 14,273 products, 1.8 MB of JSON
  (0.5 MB compressed in the APK), from Open Food Facts' data export of 2026-12-19. Croatia
  alone would be 6,045 products (0.8 MB); the neighbours roughly double the hits for a small
  cost, so they are in. They live in the food catalogue (left out of backups) and update
  through the same versioned files as the USDA list (F1 of change 0016).
- **Lookup order for a barcode:** a barcode the person linked to a food on this phone, then
  the offline products, then Open Food Facts online (`/api/v2/product/<code>`). Found: the
  selected food sheet opens on it. Not found: "No product for 3850000000000", with "Pick a
  food for this barcode": search opens, and the food the person adds is remembered for that
  barcode on the phone (backed up with their data), so the next scan finds it.
- **Search** shows USDA foods and Open Food Facts products together, generic USDA foods first,
  each row labelled with its source ("USDA", or the brand and "Open Food Facts"). Source
  chips filter: All, USDA, Open Food Facts. At the end of results for a typed word, "Search
  Open Food Facts online" fetches matching products from the online database (one request
  per tap: its search allows 10 a minute).
- **Offline state:** when Open Food Facts can't be reached, a neutral notice "You're offline.
  Foods on this phone still work." with Retry, in place of the online results. A failed
  online lookup is never shown as "not found".
- **Open Food Facts' terms:** every request sends `User-Agent: Peak/<version> (Android;
  <contact>)`; lookups are read-only and stay under 100 a minute (product) and 10 a minute
  (search); the footer reads "Data: USDA FoodData Central · Open Food Facts (ODbL)" and
  Licences in Profile already lists Open Food Facts. See design.md for redistributing the
  subset under the ODbL.
- **Logging** an Open Food Facts product copies it into Peak's own database (source OFF, with
  its barcode), as change 0016 does for USDA foods.

## Out of Scope

- The Food API on Cloudflare (TOM-106); it can take over the online calls later.
- "Mine" (custom foods) and "Add by hand" (TOM-119); the not-found state offers picking a
  food, not entering one from the label.
- Branded USDA foods, photos and ingredients from Open Food Facts, contributing to Open Food
  Facts.

## Decisions

| # | Question | Options | Decision |
|---|---|---|---|
| O1 | How to scan | A: Google's code scanner (Play services shows the camera; no permission). B: CameraX and ML Kit in the app (CAMERA permission, prompt, Data safety entry). | **A** (Tomislav: avoid new permissions and Play declarations). Needs Google Play services; phones without it can still type the barcode. |
| O2 | Where lookups go | A: Open Food Facts directly with a custom User-Agent. B: through the Food API (TOM-106, not built). | **A** (Tomislav). |
| O3 | Offline subset | A: Croatia only (6,045, 0.8 MB). B: Croatia and its neighbours (14,273, 1.8 MB). C: none, online only. | **B**: the coordinator's instruction allowed neighbours "if it stays reasonable"; 0.5 MB in the APK is. |
| O4 | Barcode not found | A: search USDA and remember the barcode for the picked food. B: only "not found". | **A** (Tomislav). |
| O5 | Online text search | A: a "Search Open Food Facts online" row at the end of results (one request a tap). B: search online as the person types (would hit the 10 a minute limit). C: barcodes only online. | Open, built with **A**. |
| O6 | Contact in the User-Agent | A: `info@coralforge.dev`, set per flavour as `off.contact` in application.properties. B: none (Open Food Facts asks for one and may block anonymous apps). | Open, built with **A** as a setting that is empty in the templates; with it empty the User-Agent ends at "(Android)". |

## Impact

- Library: `com.google.android.gms:play-services-code-scanner` (Play services module; merged
  manifest checked in design.md: no new permission).
- `peak_database` version 9: `barcode_link` (barcode → food). Change 0017 (Progress) may also
  raise the version; whichever merges second renumbers its migration.
- Food catalogue version 2: `catalog_product` and its search index (the catalogue is
  rebuilt from the files, so no migration).
- Network: Open Food Facts (`world.openfoodfacts.org`). Play's Data safety: barcodes typed or
  scanned are sent to Open Food Facts to look up a product; not linked to the person, not
  stored by Peak's developer.
