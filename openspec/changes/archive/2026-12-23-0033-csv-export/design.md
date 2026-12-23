# Design: 0033 Export to CSV files, and import Peak's own files back

Behaviour is in [proposal.md](proposal.md) and the specs; this file says how. Mock-ups 02, 07 and
08 are rendered by the uncommitted `ImportExportMockupTest.kt` in `~/Developer/PeakKt-tom144`
(reference only).

## Screens and States

### Import and export (changed, `ImportExportScreen.kt` + new `ImportExportViewModel.kt`)

- Import card: the From a Peak export row (`Icons.Outlined.Description` in `data.goal`), tag
  `import-export-peak`, between From Hevy and the note. Its picker result navigates to the import
  route with `source = PEAK`.
- Export card (`ExportCard.kt`): title line "Export" with `last <date>` on the right
  (`import-export-last-export`, date with `IMPORT_DATE_SKELETON`), the body, two `ExportTile`s
  and the pill button `import-export-export`, then the share note.
  - `ExportTile`: a `Surface` with `shapes.extraLarge`, toggleable (`Role.Checkbox`, minimum touch
    target by padding). Ticked: `family.soft` fill, `onSoft` content, `CheckCircle`; unticked:
    transparent with an `outlineVariant` border, `Circle` in `outline`; nothing logged:
    `surfaceContainerLow`, `onSurfaceVariant`, no check, not clickable. Icons `Straighten`
    (`data.measurements`) and `Restaurant` (`data.carbs`). Tags `import-export-tile-measurements`
    and `import-export-tile-food`, subtitles `…-sub`.
  - What's in the files card (`import-export-files`): a row per kind with a tinted `Description`
    circle, the file name for today, the columns in monospace and the note.
- `ImportExportViewModel` state: `measurementDays`, `foodDays` (null while loading),
  `measurementsTicked`, `foodTicked` (start true; a kind with 0 days counts as unticked),
  `lastExport: LocalDate?`, `exporting`. Actions: `ToggleMeasurements`, `ToggleFood`, `Export`.
  Event: `Share(uris: List<String>)`; the screen builds the chooser intent
  (`ACTION_SEND_MULTIPLE` for two, `ACTION_SEND` for one, `text/csv`, `EXTRA_STREAM`,
  `ClipData` with every URI, `FLAG_GRANT_READ_URI_PERMISSION`, `Intent.createChooser`). After the
  files are written the ViewModel stores today as the last export.
- Export failure (writing the cache fails): a snackbar-free error line under the button,
  `import-export-export-error`, real error colours (the export failed); the button works again.

### Import a Peak export (`HevyImportScreen` / `HevyImportViewModel`, by source)

- `HevyImportRoute(uri, source: String = "HEVY")`; the ViewModel reads `source` from
  `SavedStateHandle`. Title `hevy_title` or `peak_import_title`.
- A Peak measurements file becomes a `HevyFile` with the new `HevyColumn.ARMS` and `THIGHS`
  (one value), so `HevyImportPlanner`, `HevyPreview` and `importHevy` work unchanged:
  `hasArms`/`hasThighs` only look at the sided columns, so no Arms and thighs card. The planner
  takes the `sourceApp` for entries kept in Peak (`HEVY_SOURCE` or `PEAK_FILE_SOURCE`) and treats
  both as Peak's own imports. The preview hides Hevy's left-out note for a Peak file, and the
  overwrite option reads "Overwrite with the file's".
- A Peak food log: new states `FoodPreview` and `FoodDone` in `HevyImportState`, drawn by
  `FoodLogPreview.kt`: FileCard, In this file (`peak-food-kind-foods`, `peak-food-kind-quick`
  with `-count`, families `data.carbs` and `data.protein`), Days Peak already has
  (`hevy-existing-…` tags reused), the save error and the `hevy-import` button. Done reuses the
  Done card layout with the food counts and `peak-see-nutrition`.
- CantRead gets the reason `NOT_PEAK` (`peak_cant_read`).

## Navigation

- `ImportExportScreen(onBack, onFilePicked: (uri, source) -> Unit)`.
- See it on Nutrition: `navigateToTab(BottomNavDestination.Nutrition)`.

## Data and API

No API and no schema change.

- `core/data/importexport/PeakCsv.kt`: the column names, file-name prefixes and the date format.
- `PeakCsvWriter` (pure): `measurements(rows: List<Measurement>): String` (per day and kind the
  latest by timestamp, then id), `foodLog(entries: List<BlockLogWithFood>, zone): String`;
  `DecimalFormat` with `DecimalFormatSymbols(Locale.ROOT)` (`0.0#` for measurements, `0.##` for
  food); RFC 4180 quoting.
- `PeakExportReader` (pure): `parse(name, text, today): PeakReadResult` with `Measurements(HevyFile)`,
  `FoodLog(FoodLogFile)`, `NotPeak`, `NothingToImport`. Uses `CsvReader`.
- `FoodLogFile(name, days: SortedMap<LocalDate, List<FoodLogRow>>, unreadableRows)`, `FoodLogRow(
  time, food, grams, kcal, macros)`; `FoodLogImportPlanner.plan(file, loggedDates, choice)` →
  `FoodLogImportPlan(days to write, replace, existingDays, skippedDays, foods, quickAdds)`.
- `NutritionRepository.importFoodLog(plan)`: one `Transactor.transaction`; per day, delete its
  entries when replacing (new `BlockLogDao.deleteDate`), store the planned target, insert food rows
  (food by `FoodDao.findByName`, else `CatalogFoodDao.findByName` on non-hidden rows copied into
  `food` as USDA), and one quick-add entry with the summed macros and kcal. Times: the row's time
  on its day in the clock's zone.
- `CsvExporter` (`@ApplicationContext`): reads `MeasurementDao.getAllSync()` and
  `BlockLogDao.getAllWithFood()`, empties `cacheDir/export/`, writes the ticked files, returns
  their `FileProvider` URIs (`${applicationId}.export`). Manifest `<provider>` with
  `exported=false`, `grantUriPermissions=true`, `res/xml/export_paths.xml` (`cache-path
  name="export" path="export/"`).
- `PeakPreferencesDataSource.lastExportDate: Flow<LocalDate?>` and `setLastExportDate`.
- Day counts: `MeasurementDao.observeDayCount()` and `BlockLogDao.observeLoggedDates()`.

## Technical Choices

- Reuse `HevyFile` for Peak's measurements so the preview, saving rules and Health Connect push
  stay one code path (ticket's request).
- The share intent is built in the screen, which owns the `Context` that starts activities; the
  ViewModel only hands over URIs.
- No library: `FileProvider` is in `androidx.core`, already on the classpath.

## Risks

- The share menu (`com.android.intentresolver` on Android 14 and later) differs between versions;
  the flow only checks that Peak's chooser title shows.
- Catalogue name lookups scan `catalog_food` (no index on `name`); a food log has a few dozen
  distinct names, each looked up once per import.
