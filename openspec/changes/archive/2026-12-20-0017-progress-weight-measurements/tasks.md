# Tasks: 0017 Progress: weight and measurements

Decisions agreed 2026-12-19 (proposal). Photos are change 0020, TOM-102 change 0021.

## 1. Data and logic

- [x] 1.1 `HealthConnectRepository`: read weight and body fat for a range, write them with `clientRecordId = "peak-<type>-<date>"`, check write permission; unit tests with a fake client
- [x] 1.2 `MeasurementRepository`: observe measurements, save today's entry (Room, then Health Connect), Undo, `sync()` (full history first, then 30 days; upsert by ID, match Peak's own, delete vanished, push Peak-only); DataStore flag for the first full sync; unit tests in `MeasurementRepositoryImplTest`
- [x] 1.2a (D2) WorkManager and Hilt's worker integration through `libs.versions.toml`; `HealthSyncWorker`, hourly unique periodic work, `@IoDispatcher`; Hilt `Configuration.Provider` in `PeakApplication`; ask for the background and history permissions; sync right after connecting
- [x] 1.3 `core/domain/WeightTrend.kt`: daily value, weekly average, This week, since start, 8 weekly points, To goal; move Home's `buildWeeklyWeight` onto it; unit tests
- [x] 1.4 `MeasurementValidation` (ranges in each unit, decimal comma) and `ProgressViewModel` (one `ProgressUiState`, sheet draft, save result, refresh, snackbar with Undo); Home and Profile ViewModels sync on start; unit tests

## 2. Screens

- [x] 2.1 Progress screen: first day, loaded, refreshing, read failed; FAB; strings in `values` and `values-hr`; previews (light and dark, font scale)
- [x] 2.2 Weight card (default, empty, no goal, no body fat, lb, not connected) and the 8-week chart with its content description; previews
- [x] 2.3 Measurements card (default, empty, inches); previews
- [x] 2.4 New measurement sheet (kg/cm, lb/in, invalid, saving, not connected note); previews; test IDs from design.md, `testTagsAsResourceId` inside the sheet

## 3. Flows

- [x] 3.1 Update `.maestro/shared-ui/bottom-nav-tabs.yaml` for the modified scenario (Progress no longer "Coming soon"), in its own commit saying why
- [x] 3.2 `.maestro/progress/first-day.yaml`, `log-weight.yaml`, `log-measurements.yaml`, `units.yaml`, `invalid.yaml` (Health Connect denied)
- [x] 3.3 `.maestro/progress/health-connect-sync.yaml`, `health-connect-connect-later.yaml`, `health-connect-write-refused.yaml` (manual instead, with the reason, if Maestro can't refuse one Health Connect permission); each flow passes, and fails without the change

## 4. Changelog, checks and verification

- [x] 4.1 Add a line to CHANGELOG.md under Unreleased, for the people who use the app, ending with TOM-104 (and TOM-113)
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass (JDK 21); `./gradlew --stop` after
- [x] 4.3 Verify on Android with the verify-change skill (`prodRelease` on emulator-5554 under `~/Developer/.peak-emulator-lock`); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-19: Drafted from TOM-104, TOM-113, TOM-102 and the canvas pages "Core" and "Progress · features" (read through the artifact tools). Proposed split: 0017 this change, 0018 photos, 0019 TOM-102 (pace banner, rules, adaptive maintenance). Branch from origin/main 6c3fb49; rebase once TOM-141 (0013) and TOM-142 (0014) merge, then flows use `APP_ID=dev.coralforge.peak`.
- 2026-12-19: Decisions recorded; rebased on origin/main 7c58605 (TOM-141 and TOM-142 merged), so flows use `APP_ID=dev.coralforge.peak`.
- 2026-12-19: Built. Maestro sets single Health Connect permissions by full name
  (`android.permission.health.WRITE_WEIGHT: deny` under `launchApp: permissions`), checked on
  emulator-5554 with `dumpsys package`, so scenario "Without write access…" has a real flow.
- 2026-12-19: Asking for past data and background access adds Health Connect's second screen,
  "Allow additional access for Peak?". `.maestro/_peak/allow-all-health-connect.yaml` answers
  both screens; `onboarding/health-connect-allow.yaml` and `profile/health-connect-connect.yaml`
  use it (own commit).
- 2026-12-19: WorkManager merges four normal permissions into the manifest (WAKE_LOCK,
  RECEIVE_BOOT_COMPLETED, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE): granted at install, no
  prompt, no Play declaration. `HealthSyncWorker.syncNow` exists but isn't called: Home and
  Profile sync right after permissions are granted.
- 2026-12-19: Home's weight card opens the Progress tab (was the "Weight" placeholder); its value
  has the test ID `home-weight-value`.
- 2026-12-19: The first flow run found a sync bug: an entry logged offline lost to an older Peak
  record of the same day in Health Connect. Fixed (the later one wins), with unit tests.
- 2026-12-20: Verified on emulator-5560 (Tomislav gave Progress its own emulator; lock
  `~/Developer/.peak-emulator-lock-5560`): 68/68 flows passed (all but `no-health-connect`),
  over a full run and reruns after `device offline` blips. Five Profile flows now open Profile
  with Health Connect denied, because Health Connect's weigh-ins from earlier runs reached
  their "fresh install" (own commit). Report `.agents/runs/0017-progress-weight-measurements/report.md`
  (not committed).
- 2026-12-19: The `measurement` table, its DAO and the Health Connect weight and body fat permissions already exist; no Room migration is needed.
