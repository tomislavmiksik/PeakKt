# Tasks: 0011 Tracking: kcal and macros instead of blocks

<!-- Starts once the decisions in proposal.md are taken. Group 1 and 2.1 to 2.3 can be built
     before TOM-114 is on main; 2.4 and the flows need its Profile screen. -->

## 1. Data and logic

- [ ] 1.1 `NutritionTracking` enum; `PeakPreferencesDataSource`: `nutrition_tracking` key, `trackingFlow` (default Blocks, unknown value → Blocks), `setTracking`; kept separate from TOM-136's `distance_unit` additions. Unit test with a test DataStore
- [ ] 1.2 Grams and kcal for display: target grams (blocks × size), "to go" / "over goal" in whole grams, button gram labels; unit tests for the scenarios' numbers (100 / 150 / 50 g, 1670 and 180 kcal, 125 / 100 g → 25 g over)
- [ ] 1.3 `NutritionViewModel`, `HomeViewModel` and `MyRegimenViewModel` read the tracking choice into their UI state; unit tests for both modes

## 2. Screens

- [ ] 2.1 `TrackingDialog` component as on the canvas (radio rows, note, Cancel / OK), with test IDs and `testTagsAsResourceId`; previews (Blocks, Calories and macros selected; light/dark; font scale)
- [ ] 2.2 Nutrition today in Calories and macros: "Macros today", kcal summary, gram rows with bars, gram button labels and content descriptions, snackbar and Logged today in grams; strings; previews for both modes (empty, logged, over goal)
- [ ] 2.3 Home's Nutrition card and My regimen in Calories and macros (gram values, kcal line, block size note); previews for both modes. Screenshots of 2.2 and 2.3 to Tomislav before the flows (the layout isn't on the canvas)
- [ ] 2.4 After rebasing on main with TOM-114: wire the dialog into Profile's Tracking row (value, "Coming soon" removed), Profile view model reads and saves the choice; copy TOM-114's `profile` Tracking row requirement into `specs/profile/spec.md` under MODIFIED; validate

## 3. Flows

- [ ] 3.1 Helper `.maestro/_peak/use-macros.yaml` (Profile → Tracking → Calories and macros → OK); `.maestro/nutrition/tracking-dialog.yaml`, `tracking-switch.yaml`
- [ ] 3.2 `.maestro/nutrition/macros-first-day.yaml`, `macros-log.yaml`, `macros-over-goal.yaml`, `home-card-macros.yaml`, `.maestro/regimen/overview-macros.yaml`; each passes, and fails without the change; the existing block flows still pass

## 4. Changelog, checks and verification

- [ ] 4.1 Add a line to CHANGELOG.md under Unreleased (Added): "Choose to see nutrition as calories and grams instead of blocks, in Profile's Tracking. (TOM-137)"
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt` passes (JDK 21)
- [ ] 4.3 Verify on Android with the verify-change skill (`prodRelease` on emulator-5554); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-18: Draft. Tracking choice in DataStore, not Room (Tomislav). Merge order 0009 (TOM-136), 0010 (TOM-114), then this; 2.4 and the flows wait for TOM-114 on main. Expect a small conflict with TOM-136 in `PeakPreferencesDataSource`. The kcal layout isn't on the canvas: proposal.md describes it; screenshots at 2.3.
- 2026-12-18: Scenarios agreed; every decision taken as recommended (A, A, A) and the assumptions confirmed (Tomislav).
- 2026-12-18: One change for the whole ticket (7 scenarios, no Room change), as Tomislav prefers fewer, bigger changes.
