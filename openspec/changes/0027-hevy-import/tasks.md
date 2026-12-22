# Tasks: 0027 Import from Hevy, with Profile's Your data and Preferences cards

<!-- Groups follow the commit order (implement-change skill): data, screens, flows, then the
     changelog and checks. -->

## 1. Data and logic

- [ ] 1.1 `core/data/importexport/CsvReader.kt` with unit tests (quotes, doubled quotes, BOM, CRLF, empty lines)
- [ ] 1.2 `HevyMeasurementsParser.kt` with unit tests (Hevy header in any order, workout header, other files, dates, empty/0/bad/out-of-range cells, unreadable rows, duplicate and future days)
- [ ] 1.3 `HevyImportPlanner.kt` with unit tests for every cell of the saving table, earlier `com.hevy` rows, day counts and the arms and thighs picks
- [ ] 1.4 `MeasurementDao` range query and `MeasurementRepository.importHevy` (one transaction, best-effort push, Written/Refused) with repository tests against fakes
- [ ] 1.5 `ProgressRangeRequests` and its use in `ProgressViewModel`, with a ViewModel test

## 2. Screens

- [ ] 2.1 Profile: Your data and Preferences cards, tinted row icons, soft avatar, Import and export row; previews light/dark/font scale updated
- [ ] 2.2 Import and export screen with the file picker and its previews
- [ ] 2.3 Import from Hevy screen and ViewModel (Reading, Preview, Importing, Done, CantRead, SaveFailed), previews for each state, test IDs from design.md
- [ ] 2.4 Routes in `MainNavigation.kt` and `MainScreen`; See it on Progress opens the All range
- [ ] 2.5 Strings in `values` and `values-hr` (plurals with one/few/other); list them for Tomislav's review under Notes

## 3. Flows

- [ ] 3.1 `.maestro/import-export/push-fixtures.sh` (made-up values only) and `.maestro/_peak/pick-download-file.yaml`; AGENTS.md Flows line on running the script first
- [ ] 3.2 `open-from-profile.yaml`, `hevy-preview.yaml`, `hevy-wrong-file.yaml`, `hevy-import-progress.yaml`
- [ ] 3.3 `hevy-keep-peak.yaml`, `hevy-overwrite.yaml`, `hevy-arms-thighs.yaml`, `hevy-health-connect.yaml`
- [ ] 3.4 Update `.maestro/profile/overview.yaml` for Your data and Preferences

## 4. Changelog, checks and verification

- [ ] 4.1 Add a line to CHANGELOG.md under Unreleased (Added), ending with TOM-150
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` on JDK 21 passes; `./gradlew --stop`
- [ ] 4.3 Verify on emulator-5554 under the shared lock (verify-change skill), after Tomislav decides how to fix its Health Connect; link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-21: Spec written by the TOM-150 agent; waiting for Tomislav on the scenarios and the
  Hips decision. Mock-up code in `~/Developer/PeakKt-tom144` is reference only, never copied.
  Never use `~/Downloads/measurement_data.csv`.
- 2026-12-21: Tomislav agreed to the scenarios and the recommendations: Hips left out (named in
  the note), earlier `com.hevy` rows matched and never added again (unit test), "Masno tkivo".
- 2026-12-21: Corrected the GIVEN data of "The preview counts what's in the file", "A wrong
  file imports nothing", "Imported weigh-ins show on Progress" and "Also save to Health
  Connect": onboarding saves About you's weigh-in (94.1 kg today) as Peak's own, so a fresh
  install already has today and Keep Peak's imports 9 of the fixture's 10 days. Scenario names
  and what they check are unchanged; the numbers follow the app. Fixture weights are 91.0 kg
  on the 9 earlier days and 90.0 kg today.
