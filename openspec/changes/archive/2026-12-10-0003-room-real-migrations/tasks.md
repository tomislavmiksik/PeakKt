# Tasks: 0003 Room: real migrations instead of wiping data

## 1. Database and preferences

- [x] 1.1 `PeakDatabase`: add `autoMigrations = [AutoMigration(from = 3, to = 4)]`; delete `MIGRATION_3_4` and leave `ALL_MIGRATIONS` empty with its doc comment updated; build passes and `app/schemas/…/4.json` is unchanged
- [x] 1.2 `DatabaseModule`: remove `fallbackToDestructiveMigration`, rename the file to `peak_database`
- [x] 1.3 `DatastoreModule`: rename the file to `peak_preferences`
- [x] 1.4 `MigrationTest`: still passes against the auto-migration (`connectedDevDebugAndroidTest` on emulator-5554)
- [x] 1.5 Write `.maestro/local-data/restart-keeps-data.yaml`; it passes, and fails if the app wipes its data on start

## 2. Checks and verification

- [x] 2.1 `./gradlew testDevDebugUnitTest detekt` pass
- [x] 2.2 Check the manual scenario on emulator-5554: install the `main` build, onboard, install this build, see Welcome
- [x] 2.3 Verify on Android (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).

## Notes

- 2026-12-10: Decisions taken in chat with Tomislav; see proposal.md.
- 2026-12-10: `MigrationTest` passed on emulator-5554 against the auto-migration (1 of 1). It builds Room without a fallback, so a missing migration fails it.
- 2026-12-10: `restart-keeps-data.yaml` passes; it fails against a build that names the DataStore file anew on each start (checked, then reverted). Onboarding completion lives in DataStore, so this flow covers preferences; Room data across versions is covered by `MigrationTest`.
- 2026-12-10: Manual scenario "Updating an install that used the old file names starts at onboarding" checked on emulator-5554: main's prodRelease onboarded, this build installed over it with `adb install -r`, Welcome showed; after onboarding again a restart opened Home (screenshots in the 0003-manual run folder).
- 2026-12-10: Verification report: `.agents/runs/20261210-1221-0003/report.md` (18/18 on emulator-5554 after a rerun for an emulator crash, 1/1 on emulator-5556).
