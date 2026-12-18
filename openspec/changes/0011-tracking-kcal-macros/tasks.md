# Tasks: 0011 Tracking: kcal and macros instead of blocks

<!-- Starts once the decisions in proposal.md are taken. Group 1 and 2.1 to 2.3 can be built
     before TOM-114 is on main; 2.4 and the flows need its Profile screen. -->

## 1. Data and logic

- [x] 1.1 `NutritionTracking` enum; `PeakPreferencesDataSource`: `nutrition_tracking` key, `trackingFlow` (default Blocks, unknown value → Blocks), `setTracking`; kept separate from TOM-136's `distance_unit` additions. Unit test with a test DataStore
- [x] 1.2 Grams and kcal for display: target grams (blocks × size), "to go" / "over goal" in whole grams, button gram labels; unit tests for the scenarios' numbers (100 / 150 / 50 g, 1670 and 180 kcal, 125 / 100 g → 25 g over)
- [x] 1.3 `NutritionViewModel`, `HomeViewModel` and `MyRegimenViewModel` read the tracking choice into their UI state; unit tests for both modes

## 2. Screens

- [x] 2.1 `TrackingDialog` component as on the canvas (radio rows, note, Cancel / OK), with test IDs and `testTagsAsResourceId`; previews (Blocks, Calories and macros selected; light/dark; font scale)
- [x] 2.2 Nutrition today in Calories and macros: "Macros today", kcal summary, gram rows with bars, gram button labels and content descriptions, snackbar and Logged today in grams; strings; previews for both modes (empty, logged, over goal)
- [x] 2.3 Home's Nutrition card and My regimen in Calories and macros (gram values, kcal line, block size note); previews for both modes. Screenshots of 2.2 and 2.3 to Tomislav before the flows (the layout isn't on the canvas)
- [x] 2.4 After rebasing on main with TOM-114: wire the dialog into Profile's Tracking row (value, "Coming soon" removed), Profile view model reads and saves the choice; copy TOM-114's `profile` Tracking row requirement into `specs/profile/spec.md` under MODIFIED; validate

## 3. Flows

- [x] 3.1 Helper `.maestro/_peak/use-macros.yaml` (Profile → Tracking → Calories and macros → OK); `.maestro/nutrition/tracking-dialog.yaml`, `tracking-switch.yaml`
- [x] 3.2 `.maestro/nutrition/macros-first-day.yaml`, `macros-log.yaml`, `macros-over-goal.yaml`, `home-card-macros.yaml`, `.maestro/regimen/overview-macros.yaml`; each passes, and fails without the change; the existing block flows still pass

## 4. Changelog, checks and verification

- [x] 4.1 Add a line to CHANGELOG.md under Unreleased (Added): "Choose to see nutrition as calories and grams instead of blocks, in Profile's Tracking: …(TOM-137)"
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt` passes (JDK 21)
- [x] 4.3 Verify on Android with the verify-change skill (`prodRelease`; run on emulator-5560, `peak_tom114_api36`); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-18: Draft. Tracking choice in DataStore, not Room (Tomislav). Merge order 0009 (TOM-136), 0010 (TOM-114), then this; 2.4 and the flows wait for TOM-114 on main. Expect a small conflict with TOM-136 in `PeakPreferencesDataSource`. The kcal layout isn't on the canvas: proposal.md describes it; screenshots at 2.3.
- 2026-12-18: Scenarios agreed; every decision taken as recommended (A, A, A) and the assumptions confirmed (Tomislav).
- 2026-12-18: One change for the whole ticket (7 scenarios, no Room change), as Tomislav prefers fewer, bigger changes.
- 2026-12-18: 1.x, 2.1 and 2.2 done; 2.3 built, waiting for Tomislav's OK on the screenshots (`.agents/runs/20261218-0011-tracking-kcal-macros/advisory/`, not committed) before it's ticked. 2.4 and the flows wait for TOM-114 on main. The macros UI is in `ui/nutrition/components/MacrosComponents.kt` (detekt's TooManyFunctions on `NutritionComponents.kt`). The buttons are labelled with whole grams ("+13 g" for half of 25 g) as assumed; the exact 12.5 g is stored.
- 2026-12-18: Screenshots from the dev build on `peak_api33` (Android 13, no Health Connect) at emulator-5560, read-only: `mak_api36` couldn't start a second copy because emulator-5554 runs it without `-read-only`. Calories and macros was shown by a temporary, uncommitted change that made the preference default to Macros; reverted after the screenshots. Home shows its "Health Connect isn't installed" header there, which is that phone, not this change.
- 2026-12-18: 2.3 layout agreed (Tomislav, 2026-12-18). New rule from him: no fixed sizes in UI (no width/height/size with a dp value, no fixed-size dimens), only weights, fill, wrap content, intrinsic sizes and minimums. The bar uses a minimum height and its intrinsic size; in Calories and macros the three quick-log buttons share the row by equal weights, so the rows line up (`210f915`). Screenshot: `.agents/runs/20261218-0011-tracking-kcal-macros/advisory/nutrition-macros-aligned-light.png`.
- 2026-12-18: Rebased on main after TOM-114 (#21); conflicts with TOM-136's `distance_unit` and TOM-114's strings kept both sides. 2.4: Profile's Tracking row is a settings row with the choice as its value (`profile-tracking`, `profile-tracking-value`) and opens the dialog; `ProfileViewModel` reads `trackingFlow` and saves on OK. The view model and screen are one commit because the new editor needs its screen branch to compile. `profile/coming-soon.yaml` no longer checks Tracking (own commit). `profile/goal-weight-lb.yaml` got a centred scroll and a scroll to the summary (own commit, reason in it): with the Tracking row's value, Goal weight could stop under the status bar.
- 2026-12-18: 158 unit tests, detekt clean. `lintDevDebug` fails on errors already on main (listed in the report). Verification report: `.agents/runs/20261218-0011-tracking-kcal-macros/report.md` (not committed): 54/54 flows after reruns, excluding `no-health-connect`.
