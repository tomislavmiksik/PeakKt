# Tasks: 0019 Barcodes and Open Food Facts

## 1. Data and logic

- [x] 1.1 `tools/off/build_off.py` and README (ODbL); `assets/foods/off-products.json`
  (14,273 products); manifest entry `offProducts`
- [x] 1.2 Catalogue version 2: `catalog_product` with FTS; seeder and updater for the third
  file; union search with source filter; tests
- [x] 1.3 `peak_database` 10: `barcode_link`; `MigrationTest` 9 → 10
- [x] 1.4 `OpenFoodFactsClient` (User-Agent, limits, product and search); `off.contact`
  setting; `OpenFoodFactsClientTest`
- [x] 1.5 Barcode lookup and linking in `FoodRepositoryImpl` (no separate `BarcodeLookup`;
  see design.md); covered by the flows and `AddFoodViewModelTest`
- [x] 1.6 `play-services-code-scanner`; merged manifest checked for permissions
- [x] 1.7 `AddFoodViewModel`: barcode states, source chip, online search, offline; tests

## 2. Screens

- [x] 2.1 Scan button, source chips, source lines, barcode cards, offline notice, online
  section, footer; strings EN and HR; previews

## 3. Flows

- [x] 3.1 `barcode-offline`, `barcode-link`, `barcode-offline-unknown`, `source-chips`

## 4. Finish

- [ ] 4.1 CHANGELOG
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug`; `./gradlew --stop`
- [ ] 4.3 Flows on emulator-5554; report
- [ ] 4.4 Archive

## Notes

- 2026-12-19: Barcodes not found online: 3850999000010 (checked against Open Food Facts on
  2026-12-19; recheck if `barcode-link` starts failing).
- 2026-12-20: Built. The planned unknown barcode 3850999000012 has a wrong check digit, and
  Add food only looks up codes with a valid one, so the spec and flows use 3850999000010 (also
  unknown to Open Food Facts, checked 2026-12-20). Merged manifest: no new permission; ML Kit
  adds its scanner activity, init provider and Google's `datatransport` diagnostics (design.md,
  for TOM-35). `search-offline` (change 0016) now expects the footer with Open Food Facts.
  Unit tests 211, all passing; detekt and lint clean.
