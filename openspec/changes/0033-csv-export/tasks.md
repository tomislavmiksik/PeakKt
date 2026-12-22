# Tasks: 0033 Export to CSV files, and import Peak's own files back

## 1. Data and logic

- [ ] 1.1 `PeakCsv`, `PeakCsvWriter` with unit tests (latest per day and kind, quoting, Locale.ROOT, quick adds, deleted foods)
- [ ] 1.2 `PeakExportReader` with unit tests (either header in any order, other files, unreadable rows, future days, round trip with the writer)
- [ ] 1.3 `HevyColumn.ARMS`/`THIGHS`, planner source, `FoodLogImportPlanner` with unit tests
- [ ] 1.4 `NutritionRepository.importFoodLog` (name match, summed quick add, replace) with tests; DAO queries
- [ ] 1.5 `CsvExporter`, FileProvider, `export_paths.xml`, last export date in DataStore
- [ ] 1.6 `ImportExportViewModel` with unit tests (ticks, counts, nothing logged, export event, last date); `HevyImportViewModel` by source with tests

## 2. Screens

- [ ] 2.1 Import card's From a Peak export row; Export card, tiles, What's in the files; previews (light, dark, font scale, nothing logged, one unticked, Croatian)
- [ ] 2.2 Import a Peak export: titles, measurements without Hevy's note, food log preview and Done; previews
- [ ] 2.3 Navigation: source on the route, See it on Nutrition
- [ ] 2.4 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [ ] 3.1 `push-fixtures.sh`: `peak-measurements.csv`, `peak-food-log.csv` (made-up values); `_peak/pick-peak-file.yaml`
- [ ] 3.2 `export-both.yaml`, `export-untick.yaml`; `open-from-profile.yaml` updated
- [ ] 3.3 `peak-measurements-lb.yaml`, `peak-food-log.yaml`, `peak-food-log-overwrite.yaml`, `peak-wrong-file.yaml`

## 4. Changelog, checks and verification

- [ ] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-151
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 Flows on emulator-5558: `import-export/`, `profile/`, `nutrition/`, `food/`, `progress/` folders; report under `.agents/runs/0033-csv-export/`

## Notes

- 2026-12-22: Spec written by the TOM-151 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
