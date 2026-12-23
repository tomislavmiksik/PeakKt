# Tasks: 0033 Export to CSV files, and import Peak's own files back

## 1. Data and logic

- [x] 1.1 `PeakCsv`, `PeakCsvWriter` with unit tests (latest per day and kind, quoting, Locale.ROOT, quick adds, deleted foods)
- [x] 1.2 `PeakExportReader` with unit tests (either header in any order, other files, unreadable rows, future days, round trip with the writer)
- [x] 1.3 `HevyColumn.ARMS`/`THIGHS`, planner source, `FoodLogImportPlanner` with unit tests
- [x] 1.4 `NutritionRepository.importFoodLog` (name match, summed quick add, replace) with tests; DAO queries
- [x] 1.5 `CsvExporter`, FileProvider, `export_paths.xml`, last export date in DataStore
- [x] 1.6 `ImportExportViewModel` with unit tests (ticks, counts, nothing logged, export event, last date); `HevyImportViewModel` by source with tests

## 2. Screens

- [x] 2.1 Import card's From a Peak export row; Export card, tiles, What's in the files; previews (light, dark, font scale, nothing logged, one unticked, Croatian)
- [x] 2.2 Import a Peak export: titles, measurements without Hevy's note, food log preview and Done; previews
- [x] 2.3 Navigation: source on the route, See it on Nutrition
- [x] 2.4 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [x] 3.1 `push-fixtures.sh`: `peak-measurements.csv`, `peak-food-log.csv` (made-up values); `_peak/pick-peak-file.yaml`
- [x] 3.2 `export-both.yaml`, `export-untick.yaml`; `open-from-profile.yaml` updated
- [x] 3.3 `peak-measurements-lb.yaml`, `peak-food-log.yaml`, `peak-food-log-overwrite.yaml`, `peak-wrong-file.yaml`

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-151
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558: `import-export/`, `profile/`, `nutrition/`, `food/`, `progress/` folders; report under `.agents/runs/0033-csv-export/`

## Notes

- 2026-12-22: Spec written by the TOM-151 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
- 2026-12-23: Built. Food rows match Peak's `food` table by exact name, then the built-in USDA
  catalogue (`FoodRepository.localFoodIdsByName`); unmatched rows and quick adds go into the
  day's one quick-add entry. The share menu flow checks Android's "Sharing 2 files" header;
  the files' content is unit tested (`PeakCsvWriterTest`, `PeakExportReaderTest`).
- 2026-12-23: emulator-5558's Health Connect showed its first-run "Get started" screen, so
  `hevy-health-connect`'s clean-up failed once and left weigh-ins in Health Connect; they were
  deleted with `_peak/delete-health-connect-data.yaml` after tapping Get started. The export
  flows now start with every permission denied (`open-profile-offline.yaml`), so Health
  Connect's data can't change their day counts.
- 2026-12-23: Verification on emulator-5558 (prodRelease): `./gradlew testDevDebugUnitTest detekt
  lintDevDebug assembleProdRelease` passed. The change's seven flows passed (open-from-profile,
  export-both, export-untick, peak-measurements-lb, peak-food-log, peak-food-log-overwrite,
  peak-wrong-file). Regression over `import-export/`, `profile/`, `nutrition/`, `food/` and
  `progress/`: 80 of 81 passed. `profile/coming-soon.yaml` failed once: "Coming soon" on the
  Google Drive backup row was hidden under the bottom bar after the scroll. This change doesn't
  touch Profile. The rerun couldn't start because Maestro's driver kept dying on emulator-5558
  ("device server died … device offline"), although adb and Peak both worked. Still open.
- 2026-12-23: Fixed on the way: See it on Nutrition first goes back to Home, then switches tab, so
  Home no longer brings back the import's Done screen. Hevy's See it on Progress still switches
  tab directly, so it may do the same; that would be its own ticket.
- 2026-12-23: New strings for Tomislav's review (English and Croatian):

| Key | English | Croatian |
|---|---|---|
| `import_export_peak` | From a Peak export | Iz Peakova izvoza |
| `import_export_peak_sub` | A file you exported from Peak, on this phone or another | Datoteka koju si izvezao iz Peaka, na ovom ili drugom mobitelu |
| `export_title` | Export | Izvoz |
| `export_body` | Save your data as CSV files to keep, or to open in a spreadsheet. | Spremi svoje podatke kao CSV datoteke da ih sačuvaš ili otvoriš u tablici. |
| `export_last` | last %1$s | zadnji %1$s |
| `export_measurements` | Measurements | Mjere |
| `export_measurements_sub` | Weight, body fat, waist, chest, hips, arms, thighs | Težina, masno tkivo, struk, prsa, bokovi, ruke, bedra |
| `export_food` | Food log | Dnevnik prehrane |
| `export_food_sub` | Everything you logged, with grams and macros | Sve što si zapisao, s gramima i makronutrijentima |
| `export_nothing` | Nothing logged yet | Još ništa nije zapisano |
| `export_files_button` | one: Export %d file / other: Export %d files | one: Izvezi %d datoteku / few: Izvezi %d datoteke / other: Izvezi %d datoteka |
| `export_button_none` | Export | Izvezi |
| `export_share_note` | Opens Android’s share menu: save to Files or Drive, or send it. | Otvara Androidov izbornik za dijeljenje: spremi u Datoteke ili na Drive, ili pošalji. |
| `export_share_title` | Peak’s CSV files | Peakove CSV datoteke |
| `export_failed` | Couldn’t write the files. Try again. | Datoteke nisu zapisane. Pokušaj ponovno. |
| `export_files_title` | What’s in the files | Što je u datotekama |
| `export_files_measurements_note` | One row per day. Always kg and cm, whatever your units, so Peak can read it back. | Jedan redak po danu. Uvijek kg i cm, bez obzira na tvoje jedinice, da ih Peak može ponovno pročitati. |
| `export_files_food_note` | One row per entry. Quick adds have no food or grams. | Jedan redak po unosu. Brzi upisi nemaju namirnicu ni grame. |
| `peak_import_title` | Import a Peak export | Uvoz Peakova izvoza |
| `peak_overwrite` | Overwrite with the file’s | Zamijeni onima iz datoteke |
| `peak_not_export` | Not a Peak export | Nije Peakov izvoz |
| `peak_cant_read` | Peak needs a file exported from Peak: peak-measurements-….csv or peak-food-log-….csv. Nothing was imported. | Peaku treba datoteka izvezena iz Peaka: peak-measurements-….csv ili peak-food-log-….csv. Ništa nije uvezeno. |
| `peak_nothing_body` | This file has nothing Peak can import. Nothing was imported. | Ova datoteka nema ništa što Peak može uvesti. Ništa nije uvezeno. |
| `peak_kind_foods` | Foods | Namirnice |
| `peak_kind_quick` | Quick adds | Brzi upisi |
| `peak_entries` | one: %d entry / other: %d entries | one: %d unos / few: %d unosa / other: %d unosa |
| `peak_food_existing_body` | On these days Peak already has food logged. Overwrite replaces that day’s whole log. | Za ove dane Peak već ima zapisanu prehranu. Zamjena mijenja cijeli dnevnik tog dana. |
| `peak_see_nutrition` | See it on Nutrition | Pogledaj na Prehrani |
