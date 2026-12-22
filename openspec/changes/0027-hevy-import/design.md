# Design: 0027 Import from Hevy, with Profile's Your data and Preferences cards

Behaviour is in [proposal.md](proposal.md) and the specs; this file says how. The mock-ups
(01 to 06) are attached to TOM-150; their rendering code stays uncommitted in
`~/Developer/PeakKt-tom144`.

## Screens and States

### Profile (changed)

- `DataCard` splits into `YourDataCard` (Health Connect, Import and export, Backup) and
  `PreferencesCard` (Units, Language). Card titles "Your data" and "Preferences"
  (`profile_your_data`, `profile_preferences`; `profile_data` is removed).
- `SettingsRow`, `ComingSoonRow` and `HealthConnectRow` take an optional leading icon: an
  `ImageVector` in a `CircleShape` filled with `ColorFamily.soft`, tinted `onSoft`, sized by
  padding around the icon (no fixed dp size). Icons: `Icons.Outlined.FavoriteBorder`
  (`data.heart`), `Icons.AutoMirrored.Outlined.CompareArrows` or `SwapHoriz`
  (`data.measurements`), `Icons.Outlined.CloudUpload` (`data.goal`), `Icons.Outlined.Straighten`
  and `Icons.Outlined.Translate` (`data.weight`). The Coming soon row keeps its muted look.
- `Avatar` uses `data.weight.soft` / `onSoft` instead of `secondaryContainer`.
- New row: `profile-import-export` (subtitle `profile-import-export-sub`). Existing tags
  don't change.

### Import and export (new, `ui/importexport/ImportExportScreen.kt`)

Static: a `ScreenHeader` with Back, one `HomeCard` "Import" with the text, the From Hevy row
(icon `FitnessCenter` in `data.weight`) and the note (`Icons.Outlined.Info`, neutral, per the
2026-12-10 decision). Tags: `import-export-title`, `import-export-hevy`.
`rememberLauncherForActivityResult(OpenDocument())` with `text/*`, `text/csv`,
`text/comma-separated-values` and `application/octet-stream` (some file managers report CSV as
that). A picked URI navigates to Import from Hevy; cancel does nothing.

### Import from Hevy (new, `HevyImportScreen.kt` + `HevyImportViewModel.kt`)

One `StateFlow<HevyImportState>`:

| State | Shows | Tags |
|---|---|---|
| `Reading` | spinner | `hevy-loading` |
| `Preview` | file card, In this file, note, optional unreadable-rows line, optional Arms and thighs, optional Days Peak already has, optional switch, Import button | `hevy-file-name`, `hevy-file-days`, `hevy-change`, `hevy-kind-<weight\|body-fat\|waist\|chest\|arms\|thighs\|measurements>` (+`-count`), `hevy-unreadable`, `hevy-arms-<left\|right\|average>`, `hevy-thighs-<…>`, `hevy-existing-count`, `hevy-existing-keep-peak`, `hevy-existing-overwrite`, `hevy-health-connect-switch`, `hevy-import` |
| `Importing` | Preview with the button busy, Back disabled | `hevy-import` |
| `Done` | summary card, See it on Progress, Done | `hevy-done-title`, `hevy-done-dates`, `hevy-done-kind-…`, `hevy-done-skipped` (+`-count`), `hevy-done-health-connect`, `hevy-see-progress`, `hevy-done` |
| `CantRead` | file card "Not a measurement file", reason card, Choose another file | `hevy-cant-read-reason`, `hevy-choose-another` |
| `SaveFailed` | Preview with an error line; Import tries again (real error colours: the save failed) | `hevy-save-error` |
| `LoadFailed` | Peak's rows couldn't be read for the preview; Try again | `hevy-load-error`, `hevy-retry` |

Pills use `ColorFamily.soft`/`onSoft` (weight `data.weight`, body fat `data.bodyFat`, lengths
`data.measurements`, skipped muted `surfaceContainerLow`); segmented buttons use the family's
soft fill when selected. Pills and segments are circles/pills as the mock-up draws them; no
other radius changes (TOM-149). The counts and N are recomputed in the ViewModel when a pick
changes; the preview against Room is read once per file.

The URI is kept in `SavedStateHandle`; after process death the file is read again (the
picker's grant lasts for the activity's task), and a failed read shows CantRead with Choose
another file.

## Navigation

- `ImportExportRoute` and `HevyImportRoute(uri: String)` in `MainNavigation.kt`, composed in
  `MainScreen`'s `NavHost`; both count as the Home tab (as Profile does), so the bottom bar
  shows Home.
- Profile → Import and export → (picker) → Import from Hevy. Change and Choose another file
  reopen the picker from Import from Hevy and replace its file in place.
- Done pops back to `ImportExportRoute`. System Back from Preview, CantRead or Done does the
  same (predictive back is not intercepted, except while Importing, when Back is disabled).
- See it on Progress: `navigateToTab(Progress)` with a one-shot request for the All range.
  `ProgressRoute` stays a `data object` (tab state restore keys on it); the request goes
  through a small `@Singleton ProgressRangeRequests` (a `MutableStateFlow<ChartRange?>`) that
  `ProgressViewModel` consumes and clears. Back from Progress then follows the tab rules
  (Home).

## Data and API

No API and no schema change.

- `core/data/importexport/CsvReader.kt`: RFC 4180 subset (quoted fields, doubled quotes,
  commas and newlines inside quotes, BOM, CRLF/LF). Pure Kotlin, unit tested.
- `HevyMeasurementsParser.kt`: header check (has `date` and `weight_kg`, every column is one of
  Hevy's 17: `date, weight_kg, fat_percent, neck_cm, shoulder_cm, chest_cm, left_bicep_cm,
  right_bicep_cm, left_forearm_cm, right_forearm_cm, abdomen_cm, waist_cm, hips_cm,
  left_thigh_cm, right_thigh_cm, left_calf_cm, right_calf_cm`; to confirm against a real
  export's header when implementing, using a made-up file), workout export detection
  (`exercise_title`), dates `d MMM yyyy, HH:mm` with `Locale.ENGLISH` (time ignored), cells
  empty / `0` / unparsable / out of range = nothing logged. Output: `HevyFile(days:
  Map<LocalDate, HevyDay>, unreadableRows: Int, …)` with left and right kept apart so the pick
  can change without re-reading.
- `HevyImportPlanner.kt` (pure): from the file, the picks, the choice and Room's rows for those
  days, the per-day-and-kind actions (Insert, Update, InsertAfter(other), Skip) and the counts
  for the preview and Done. Unit tests cover every cell of the saving table, earlier `com.hevy`
  rows, the "day counts" rules and the arms and thighs picks.
- `MeasurementRepository.importHevy(plan, toHealthConnect): HevyImportResult`: under the
  repository's mutex, one `Transactor.transaction` that applies the actions (new rows at noon
  of their day, or one minute after another app's latest that day; `sourceApp` null with the
  switch on, `com.hevy` otherwise; an updated own row loses its `healthConnectId` so it is
  pushed again), then outside the transaction pushes unlinked weight and body fat when the
  switch is on or an own linked row was overwritten, best effort, and reports Written or
  Refused. A new DAO query reads every row in a date range for the planner.
- Many pushes: one `writeBodyRecord` per entry as today; a 200-day import is 200 small writes,
  done after the transaction, before Done shows (the button stays busy). If that proves slow, batch in
  `HealthConnectRepository` in a follow-up.
- Arms and thighs: when the picked side is missing on a day, the other side is used; averages
  round to 0.1 cm.

## Technical Choices

- **Own CSV reader, no library** (ticket): the files are small and the dialect is fixed.
- **No new table or "import" marker**: `sourceApp = "com.hevy"` is enough to keep offline
  imports out of the push and safe from the merge (which deletes only linked rows).
- **Planner separate from saving**: the preview and the save use the same plan, so the button's
  N and Done's counts can't disagree.
- **Fixtures by script**: `.maestro/import-export/push-fixtures.sh` writes the three made-up
  files with dates from `date -v-Nd` (macOS) and `adb -s emulator-5554 push`es them to
  `/sdcard/Download/`. Flows pick them in DocumentsUI by name. AGENTS.md's Flows section and
  the commands table get a line saying to run it before the import flows.

## Risks

- DocumentsUI's layout differs between Android versions; the picker steps live in one helper,
  `.maestro/_peak/pick-download-file.yaml`, so a change is fixed in one place.
- The Health Connect scenario and Profile's overview depend on emulator-5554's Health Connect,
  broken since 2026-12-21.
