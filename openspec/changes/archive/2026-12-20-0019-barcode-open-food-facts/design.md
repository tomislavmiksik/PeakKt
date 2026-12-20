# Design: 0019 Barcodes and Open Food Facts

## Data

**Offline products.** `tools/off/build_off.py` reads Open Food Facts' CSV export
(`en.openfoodfacts.org.products.csv.gz`, 1.6 GB compressed, streamed through `gunzip`, nothing
kept on disk) and keeps the products whose `countries_tags` include `en:croatia`,
`en:slovenia`, `en:bosnia-and-herzegovina`, `en:serbia` or `en:montenegro`, with a barcode of
8 to 14 digits, a name, and kcal, protein, carbs and fat per 100 g within plausible bounds
(kcal 0 to 950, each macro 0 to 100 g, together at most 101 g). Output
`assets/foods/off-products.json`: `{version, source, licence, exported, countries, count,
products: {code: {name, brands, quantity, kcal, protein, carbs, fat}}}`.

Numbers for the export of 2026-12-19 (4,973,947 products):

| Countries | Tagged | Usable | JSON | gzip |
|---|---|---|---|---|
| Croatia | 8,261 | 6,045 | 0.76 MB | 0.20 MB |
| Croatia, Slovenia, Bosnia and Herzegovina, Serbia, Montenegro | 20,022 | 14,273 | 1.76 MB | 0.47 MB |
| (for comparison) Austria / Hungary / Italy | 24,299 / 12,416 / 275,101 | | | |

**Manifest.** `assets/foods/manifest.json` gains `"offProducts": {"version", "path"}`; the
seeder and `FoodCatalogUpdater` treat it like the other two files (the newest of bundled and
downloaded wins; a broken download falls back to the bundled file). An older manifest
without the entry is read as "no download".

**Catalogue version 2** (`peak_food_catalog`, rebuilt from the files, destructive fallback):
`catalog_product(code TEXT PK, name, brand, quantity, kcal, protein, carbs, fat, searchText,
sort)`, its FTS4 table on `searchText` (name and brand, normalised as in change 0016), and
`catalog_meta.offVersion`.

**Peak's database version 10:** `barcode_link(barcode TEXT PK, foodId INTEGER NOT NULL
REFERENCES food(id) ON DELETE CASCADE, createdAt)`, an auto-migration. Logging an Open Food
Facts product copies it into `food` with `source = OFF` and `barcode`; a remembered barcode
for a USDA food is a `barcode_link` row.

## Lookup

`FoodRepository.lookupBarcode(code)` (built into the repository rather than a separate
`BarcodeLookup` class: the order is four lines and the repository already holds every source):

1. `barcode_link` → that food (as a `FoodItem` with origin of its source).
2. `food` where `barcode = code` (a product logged before).
3. `catalog_product` by code.
4. Open Food Facts online: `GET https://world.openfoodfacts.org/api/v2/product/<code>?fields=code,product_name,product_name_hr,brands,quantity,nutriments`
   - 200 with `status: 1` and the four values → found (`product_name_hr` preferred for the
     Croatian name);
   - `status: 0`, 404, or missing values → not found;
   - I/O error or 5xx or 429 → `Unreachable` (the offline state), never "not found".

Results: `Found(FoodItem)`, `NotFound(code)`, `Unreachable(code)`.

A typed code is looked up only when it has 8 to 14 digits with a valid GS1 check digit, and
only after typing pauses for 0.4 s, so the first 8 digits of a 13-digit code aren't sent to
Open Food Facts. A scanned code is looked up at once. (The barcode first planned for the flows,
3850999000012, has a wrong check digit; the flows use 3850999000010, also unknown to Open Food
Facts, checked 2026-12-20.)

The online client (`OpenFoodFactsClient`, OkHttp) sends `User-Agent: Peak/<versionName>
(Android; <off.contact>)` and keeps its own limits: at most 100 product reads and 10 searches
in any minute (a sliding window in memory; over the limit counts as `Unreachable` with no
request sent).

**Online search:** `GET https://world.openfoodfacts.org/cgi/search.pl?search_terms=<q>&json=1&page_size=20&fields=…`
only when the person taps "Search Open Food Facts online". Results show under a heading
"Online", are not stored until one is logged.

## Search

Room paging over one `UNION ALL` query of `catalog_food` and `catalog_product` matches, with a
common projection (`kind`, `id`, `name`, `nameHr`, `brand`, `kcal`, …) ordered by: generic
USDA, then Open Food Facts products, then USDA brand and restaurant entries, then name. The
source chip filters by `kind`. A query of 8 to 14 digits runs the barcode lookup instead.

## Screens

- Search field: trailing barcode icon button (`food-scan`, "Scan barcode"); chips row
  (`food-source-all`, `food-source-usda`, `food-source-off`), single choice.
- Rows: the source line under the name: "USDA" or "<brand> · Open Food Facts"
  (`food-row-<id>-source`); Open Food Facts rows use `food-row-off-<code>`.
- Barcode results: found → the selected food sheet; not found → a card "No product for
  <code>" with "Pick a food for this barcode" (`food-barcode-not-found`,
  `food-barcode-pick`); when picking, a neutral notice "Adding links <code> to this food"
  (`food-barcode-linking`); unreachable → the offline notice (`food-offline`, "You're
  offline. Foods on this phone still work.", `food-offline-retry`), muted colours as the
  project's notices.
- Footer: "Data: USDA FoodData Central · Open Food Facts (ODbL)".

## Library

`com.google.android.gms:play-services-code-scanner:16.1.0`. `GmsBarcodeScanning.getClient(context,
options).startScan()`; Play services downloads the scanner module on first use (a short wait
the first time; no prompt).

Merged manifest of `prodRelease`, checked 2026-12-20 after adding it: **no new
`<uses-permission>`** (no CAMERA; every permission in it comes from Peak's own manifest). It
adds `GmsBarcodeScanningDelegateActivity`, ML Kit's `MlKitComponentDiscoveryService` and
`MlKitInitProvider`, and Google's `datatransport` components (`transport-backend-cct`), which
ML Kit uses to send Google anonymous usage and diagnostics logs. For the Play Data safety form
(TOM-35): Google's ML Kit documentation lists what those logs hold; note it under "App
activity / diagnostics" if Google counts them as collected by the app.

## ODbL: redistributing the subset

Open Food Facts' database is under the Open Database Licence 1.0, its individual contents
under the Database Contents Licence 1.0 (images, which Peak doesn't use, are CC BY-SA). The
subset Peak ships is a derived database that is publicly distributed (inside the APK), so:

- **Attribution:** say where it comes from and under which licence wherever the data is shown
  or credited: the Add food footer, the Licences screen, and `tools/off/README.md`, with a
  link to https://world.openfoodfacts.org and https://opendatacommons.org/licenses/odbl/1-0/.
- **Share-alike:** the derived database stays under the ODbL. The JSON in
  `assets/foods/off-products.json` is offered under the ODbL (stated in its `licence` field and
  the README), and the script that makes it is in the repository, which also counts as the
  "means of creating" it. Peak's own code doesn't become ODbL: the app is a "produced work".
- **No restrictions on the data:** the file isn't encrypted or obfuscated (R8 doesn't touch
  assets).
- **Barcode links** the person makes stay on their phone and aren't distributed, so they add
  no obligation. If Peak ever publishes a database combining Open Food Facts data with its
  own (the Food API, TOM-106), that combined database must be ODbL too.
- If the app is sold, none of this changes (ODbL allows commercial use); it only matters if
  the data is mixed into a database Peak wants to keep closed.

## Tests

- Unit: `OpenFoodFactsClientTest` (parsing, User-Agent, rate limits; MockWebServer is not in
  the project, so an OkHttp interceptor answers), the seeder and updater with the third file
  (`FoodCatalogUpdaterTest`, `FoodCatalogSeederJvmTest`), `AddFoodViewModelTest` (barcode
  states, check digits, the scanner hand-over, linking, source chip, online search). The
  lookup order itself needs Room and is covered by the flows `barcode-offline` (offline
  products) and `barcode-link` (a link before online).
- Instrumented: `MigrationTest` 9 → 10, `FoodCatalogSeederTest` product search.
- Flows: typed barcodes drive the lookup; the camera scanner itself is manual (an emulator
  has no barcode to point at).
