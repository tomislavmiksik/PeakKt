# Tasks: 0007 My regimen

## 1. Data and logic

- [x] 1.1 `regimen.lastMealMinutes` column, Room migration 5 → 6 and its migration test; exported schema `6.json`
- [x] 1.2 `RegimenDao`: custom day type upsert, `deleteDayType` transaction (schedule → Rest, today's target → Rest), last meal time; instrumented tests in `NutritionDaoTest`
- [x] 1.3 `RegimenRepository` / `RegimenRepositoryImpl`: schedule, block sizes, day type save and delete, last meal time, `DayTargets.name`; unit tests in `RegimenRepositoryImplTest`
- [x] 1.4 `DayTypePlanner`: a scheduled custom type when no training is owed; `DayTypePlannerTest` cases from the nutrition delta
- [x] 1.5 `NutritionRepository`: today can be set to any day type id; the last meal time for Nutrition today; unit tests

## 2. Screens

- [x] 2.1 `MyRegimenViewModel` (one `StateFlow`, sheet and dialog drafts, validation for sizes and names); unit tests
- [x] 2.2 My regimen screen: block size, day type cards, schedule, eating window with the time picker; strings; theme tokens only; previews (loading, loaded, "Not set", invalid size; light/dark; font scale)
- [x] 2.3 Edit day type sheet and Delete dialog, with previews (new, built-in, custom, name error, dialog)
- [x] 2.4 Nutrition today: the chip opens the Today is… sheet; "Last meal by" chip; previews
- [x] 2.5 Navigation: `MyRegimenRoute` from the sheet and from onboarding's Manual; remove `PlaceholderKind.MyRegimen`
- [x] 2.6 Test IDs from design.md, with `testTagsAsResourceId` in the sheets and dialogs

## 3. Flows

- [x] 3.1 Update `.maestro/_peak/start-on-nutrition.yaml` to pick Training in the sheet, and `.maestro/onboarding/calculator-manual.yaml` and `.maestro/nutrition/day-type-switch.yaml` for the modified scenarios, each in its own commit saying why
- [x] 3.2 `.maestro/regimen/overview.yaml`, `block-size.yaml`, `block-size-invalid.yaml`, `edit-day-type.yaml`
- [x] 3.3 `.maestro/regimen/new-day-type.yaml`, `delete-day-type.yaml`, `schedule.yaml`, `eating-window.yaml`, `.maestro/nutrition/custom-day-type.yaml`; each passes, and fails without the change

## 4. Changelog, checks and verification

- [x] 4.1 AGENTS.md: add the exception that this change carries TOM-105 and TOM-118 together (decided 2026-12-14)
- [x] 4.2 Add lines to CHANGELOG.md under Unreleased, for the people who use the app, ending with TOM-105 / TOM-118
- [x] 4.3 `./gradlew testDevDebugUnitTest detekt` and the instrumented `NutritionDaoTest` pass (JDK 21)
- [x] 4.4 Verify on Android with the verify-change skill (`prodRelease` on emulator-5554); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-14: 1.1 uses `@AutoMigration(5, 6)` (the project's pattern for additive changes), not a hand-written ALTER as design.md said. 1.5 needed no `NutritionRepository` change: `setDayType` already takes any id; Nutrition today reads day type names and the last meal time from `RegimenRepository`.
- 2026-12-14: The schedule cells are disabled, with "Set Training and Rest first.", until both built-in types are stored (after onboarding's Manual): a weekday can only name a stored day type (foreign key). The last meal time uses Material's `TimeInput` (typed hours and minutes) rather than the clock dial, which Maestro can type into. My regimen highlights the Nutrition tab, also when onboarding opens it over Home.
- 2026-12-16: Verified at `dfffea3` on Android: 36/36 flows passed (emulator-5554 and, for `no-health-connect`, emulator-5556), unit tests, detekt and the instrumented database tests 15/15. Report: `.agents/runs/20261216-1316-0007-my-regimen/report.md` (not committed; posted on the PR).
- 2026-12-16: The flow `block-size-invalid` found that saving each valid keystroke saved the "2" on the way from "25" to "20", against the scenario "An empty or zero block size isn't saved". Tomislav chose to save when the field is left (Done, another field, or Back); the requirement's text, `proposal.md` and `design.md` say so now. Also fixed on the way: the last meal time followed the language's clock instead of the phone's 12/24-hour setting.
- 2026-12-14: Tomislav chose one change for TOM-105 and TOM-118. Expect a larger PR (about 14 scenarios, 9 new flows). Scenarios agreed and every decision taken as recommended (Tomislav, 2026-12-14).
