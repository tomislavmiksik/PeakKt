# Tasks: 0010 Profile and settings

Decisions agreed 2026-12-18 (all recommendations). Built on TOM-136's branch (PR #20); rebase on
main once it merges.

## 1. Data and logic

- [x] 1.0 Rebase on TOM-136's branch; add a `units` delta (MODIFIED "Unit settings", copied whole) pointing its scenarios at `.maestro/profile/overview.yaml` and `units.yaml`
- [x] 1.1 (D2) `user.goalWeightKg` and `user.goalCardioMinutesWeekly`, `@AutoMigration(6, 7)`, exported `7.json`, `MigrationTest` case for the local-data scenario
- [x] 1.2 `UserRepository`: save profile (name, height cm, birth year as 1 January, sex), step, cardio and goal weight goals; unit tests in `UserRepositoryImplTest`
- [x] 1.3 `ProfileValidation` (height in cm and in ft and in, inches 0–11, birth year for ages 13–100); unit tests
- [x] 1.4 `ProfileViewModel`: one `ProfileUiState` from user, units, latest weigh-in and Health Connect status; sheet and dialog drafts; goal steppers and start values; (D3) save → snackbar with an Undo snapshot; feedback intent and the no-email-app fallback; unit tests in `ProfileViewModelTest`

## 2. Screens

- [x] 2.1 Profile and settings screen: header card and the Goals, Nutrition, Data and About cards; strings; theme tokens only; previews (new install, filled in, lb / ft in / mi, Not connected, Not installed; light and dark; font scale)
- [x] 2.2 Edit profile sheet (cm and ft-in variants, (D3) error states) with previews
- [x] 2.3 Edit goal sheet (steps with presets and average, cardio, goal weight in kg and lb) with previews
- [x] 2.4 (D5) Units dialog with three two-segment switches, with previews
- [x] 2.5 (D1) "Coming soon" rows and the disabled backup switch, with previews
- [x] 2.6 Health Connect row actions, Send feedback (address in `profile_feedback_email`, placeholder until Tomislav gives it), version from `BuildConfig`
- [x] 2.7 Wire `ProfileRoute` and My regimen in `MainScreen`; remove the empty-state Profile; test IDs from design.md, with `testTagsAsResourceId` inside the sheets and the dialog

## 3. Flows

- [x] 3.1 Update `.maestro/shared-ui/header-avatar-profile.yaml` for the modified scenario ("Profile and settings" instead of the empty state), in its own commit saying why
- [x] 3.2 `.maestro/profile/overview.yaml`, `navigation.yaml`, `edit-profile.yaml`, `edit-profile-feet-inches.yaml`, `edit-profile-invalid.yaml`
- [x] 3.3 `.maestro/profile/edit-goals.yaml`, `goal-weight-lb.yaml`, `units.yaml`, `save-undo.yaml`, `coming-soon.yaml`
- [x] 3.4 `.maestro/profile/health-connect-connect.yaml` (launch with permissions denied) and `health-connect-missing.yaml` (tag `no-health-connect`, `peak_api33`); each flow passes, and fails without the change

## 4. Changelog, checks and verification

- [x] 4.1 (D3) AGENTS.md: note that this change carries TOM-114 with its sub-issue TOM-133 (decided 2026-12-18)
- [x] 4.2 Add lines to CHANGELOG.md under Unreleased, for the people who use the app, ending with TOM-114 (and TOM-133)
- [x] 4.3 `./gradlew testDevDebugUnitTest detekt` and the instrumented `MigrationTest` pass (JDK 21)
- [x] 4.4 Verify on Android with the verify-change skill (`prodRelease` on emulator-5554, `no-health-connect` on emulator-5556); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-18: Drafted from TOM-114, TOM-133 and the canvas page "Profile" (read through the artifact tools). The canvas's Units dialog (Metric / Imperial) predates TOM-136's three separate settings; the spec wins. Written against TOM-136's API on its branch (`Units`, `UserRepository.units` and setters, `UnitConverter`, `UnitFormat`).
- 2026-12-18: TOM-137 (0011) and TOM-138 (0012) are drafted in parallel; whichever merges after this change turns its "Coming soon" row into the real one.
- 2026-12-18: Built and verified. Report: `.agents/runs/20261218-0010-verify/report.md` (not committed; screenshots in its `screenshots/`). 49/49 flows passed: 47 on emulator-5558 (`peak_tom114_api36`, a new read-only AVD from the installed API 36 image, because the other agents' emulators hold `mak_api36`) and 2 `no-health-connect` on emulator-5564 (`peak_api33`), not on 5554/5556 as 4.4 says, because other agents used those. Unit tests 149/149, detekt clean, `MigrationTest` 4/4.
- 2026-12-18: Spec corrected: the connected Health Connect row opens Health Connect's settings, not Peak's own permission page, which Android opens only for apps holding `GRANT_RUNTIME_PERMISSIONS`.
- 2026-12-18: No fixed sizes (Tomislav's rule of today): Profile's avatar is sized by its content instead of `header_avatar_size`.
- 2026-12-18: Open: the Send feedback address is the placeholder `feedback@example.com` in `profile_feedback_email` until the alias exists.
