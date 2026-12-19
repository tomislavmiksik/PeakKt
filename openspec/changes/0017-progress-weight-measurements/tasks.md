# Tasks: 0017 Progress: weight and measurements

Decisions agreed 2026-12-19 (proposal). Photos are change 0020, TOM-102 change 0021.

## 1. Data and logic

- [ ] 1.1 `HealthConnectRepository`: read weight and body fat for a range, write them with `clientRecordId = "peak-<type>-<date>"`, check write permission; unit tests with a fake client
- [ ] 1.2 `MeasurementRepository`: observe measurements, save today's entry (Room, then Health Connect), Undo, `sync()` (full history first, then 30 days; upsert by ID, match Peak's own, delete vanished, push Peak-only); DataStore flag for the first full sync; unit tests in `MeasurementRepositoryImplTest`
- [ ] 1.2a (D2) WorkManager and Hilt's worker integration through `libs.versions.toml`; `HealthSyncWorker`, hourly unique periodic work, `@IoDispatcher`; Hilt `Configuration.Provider` in `PeakApplication`; ask for the background and history permissions; sync right after connecting
- [ ] 1.3 `core/domain/WeightTrend.kt`: daily value, weekly average, This week, since start, 8 weekly points, To goal; move Home's `buildWeeklyWeight` onto it; unit tests
- [ ] 1.4 `MeasurementValidation` (ranges in each unit, decimal comma) and `ProgressViewModel` (one `ProgressUiState`, sheet draft, save result, refresh, snackbar with Undo); Home and Profile ViewModels sync on start; unit tests

## 2. Screens

- [ ] 2.1 Progress screen: first day, loaded, refreshing, read failed; FAB; strings in `values` and `values-hr`; previews (light and dark, font scale)
- [ ] 2.2 Weight card (default, empty, no goal, no body fat, lb, not connected) and the 8-week chart with its content description; previews
- [ ] 2.3 Measurements card (default, empty, inches); previews
- [ ] 2.4 New measurement sheet (kg/cm, lb/in, invalid, saving, not connected note); previews; test IDs from design.md, `testTagsAsResourceId` inside the sheet

## 3. Flows

- [ ] 3.1 Update `.maestro/shared-ui/bottom-nav-tabs.yaml` for the modified scenario (Progress no longer "Coming soon"), in its own commit saying why
- [ ] 3.2 `.maestro/progress/first-day.yaml`, `log-weight.yaml`, `log-measurements.yaml`, `units.yaml`, `invalid.yaml` (Health Connect denied)
- [ ] 3.3 `.maestro/progress/health-connect-sync.yaml`, `health-connect-connect-later.yaml`, `health-connect-write-refused.yaml` (manual instead, with the reason, if Maestro can't refuse one Health Connect permission); each flow passes, and fails without the change

## 4. Changelog, checks and verification

- [ ] 4.1 Add a line to CHANGELOG.md under Unreleased, for the people who use the app, ending with TOM-104 (and TOM-113)
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass (JDK 21); `./gradlew --stop` after
- [ ] 4.3 Verify on Android with the verify-change skill (`prodRelease` on emulator-5554 under `~/Developer/.peak-emulator-lock`); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-19: Drafted from TOM-104, TOM-113, TOM-102 and the canvas pages "Core" and "Progress · features" (read through the artifact tools). Proposed split: 0017 this change, 0018 photos, 0019 TOM-102 (pace banner, rules, adaptive maintenance). Branch from origin/main 6c3fb49; rebase once TOM-141 (0013) and TOM-142 (0014) merge, then flows use `APP_ID=dev.coralforge.peak`.
- 2026-12-19: Decisions recorded; rebased on origin/main 7c58605 (TOM-141 and TOM-142 merged), so flows use `APP_ID=dev.coralforge.peak`.
- 2026-12-19: The `measurement` table, its DAO and the Health Connect weight and body fat permissions already exist; no Room migration is needed.
