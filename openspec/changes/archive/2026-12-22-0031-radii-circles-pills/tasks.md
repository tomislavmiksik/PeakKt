# Tasks: 0031 Radii: circles and pills for badges and chips

## 1. Screens and shared components

- [x] 1.1 `Shape.kt`'s comment lists the radii in use (circles, pills, large/extraLarge)
- [x] 1.2 `PeakSnackbar` with `shapes.large`; previews still cover each tone
- [x] 1.3 `ScreenHeader`'s avatar in `data.weight` soft/onSoft; previews in light and dark
- [x] 1.4 Add food: source chips and the sheet's shortcut chips as pills (`CircleShape`),
      `FoodNotice` with `shapes.large`; previews

## 2. Flows

- [x] 2.1 `.maestro/food/corners.yaml` (screenshots for the report);
      `.maestro/shared-ui/header-avatar-profile.yaml` still passes

## 3. Changelog, checks and verification

- [x] 3.1 Add a line to CHANGELOG.md under Unreleased, ending with TOM-149
- [x] 3.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass
- [x] 3.3 Verify on emulator-5554 (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-22: Decisions taken on the agent's recommendation under Tomislav's standing
  instruction (proposal.md). No new strings.
- 2026-12-22: Verified on emulator-5558 with a trimmed run (food, shared-ui, and one flow each
  for Progress, Nutrition and My regimen: 32 of 32 passed). The full suite was cut for time and
  the host's memory. Report: `.agents/runs/0031-radii-circles-pills/report.md`.
