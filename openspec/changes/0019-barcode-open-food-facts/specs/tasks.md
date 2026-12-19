# Tasks: 0019 Barcodes and Open Food Facts

## 1. Data and logic

- [ ] 1.1 `tools/off/build_off.py` and README (ODbL); `assets/foods/off-products.json`
  (14,273 products); manifest entry `offProducts`
- [ ] 1.2 Catalogue version 2: `catalog_product` with FTS; seeder and updater for the third
  file; union search with source filter; tests
- [ ] 1.3 `peak_database` 9: `barcode_link`; `MigrationTest` 8 → 9
- [ ] 1.4 `OpenFoodFactsClient` (User-Agent, limits, product and search); `off.contact`
  setting; `OpenFoodFactsClientTest`
- [ ] 1.5 `BarcodeLookup` and repository linking; `BarcodeLookupTest`
- [ ] 1.6 `play-services-code-scanner`; merged manifest checked for permissions
- [ ] 1.7 `AddFoodViewModel`: barcode states, source chip, online search, offline; tests

## 2. Screens

- [ ] 2.1 Scan button, source chips, source lines, barcode cards, offline notice, online
  section, footer; strings EN and HR; previews

## 3. Flows

- [ ] 3.1 `barcode-offline`, `barcode-link`, `barcode-offline-unknown`, `source-chips`

## 4. Finish

- [ ] 4.1 CHANGELOG
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug`; `./gradlew --stop`
- [ ] 4.3 Flows on emulator-5554; report
- [ ] 4.4 Archive

## Notes

- 2026-12-19: Barcodes not found online: 3850999000012 (checked against Open Food Facts on
  2026-12-19; recheck if `barcode-link` starts failing).
