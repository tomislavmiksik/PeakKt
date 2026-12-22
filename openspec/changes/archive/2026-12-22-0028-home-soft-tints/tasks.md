# Tasks: 0028 Home: soft tinted icon badges, chips and week bars

## 0. Decisions

- [x] 0.1 Tomislav agrees to the scenarios and decides the badge size and the dark week bars
      (proposal, Decisions); set `Status: agreed`

## 1. Data and logic

- [x] 1.1 Small functions for the tints: an exercise category's `ColorFamily` (null for Other)
      and a week day's bar colour role (neutral, soft, full), in `ui/home/components`
- [x] 1.2 `ActivityTintTest` checks each category and each kind of day (future, empty, under
      the goal, at the goal); `./gradlew testDevDebugUnitTest` passes

## 2. Screens

- [x] 2.1 `TodayTilesGrid`: soft circle badges (sleep, heart, activity for Burned and Active),
      previews in light, dark and font scale, default and no data
- [x] 2.2 `WeightCard` and `RecentActivityCard`: circle badges in the weight and category tints;
      previews cover every category (add running, cycling and other to the default preview)
- [x] 2.3 `ClimbCard` chip as an activity soft pill; `WeekChartCard` bars from 1.1
- [x] 2.4 Render the Home previews before and after, light and dark, to
      `.agents/runs/0028-home-soft-tints/` with a throwaway test (never committed); show
      Tomislav at the first-screen check-in

## 3. Changelog, checks and verification

- [x] 3.1 Add a line to CHANGELOG.md under Unreleased (Changed), ending with TOM-146
- [x] 3.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass (JDK 21), then
      `./gradlew --stop`
- [x] 3.3 Verify with the verify-change skill on emulator-5554 under the emulator lock: the
      existing Home flows still pass where Health Connect works (it is broken on
      emulator-5554 since 2026-12-21; ask Tomislav before wiping it), and the manual scenarios
      are checked on the renders and the device; link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-21: Spec written. No new strings. No flow can check colour, so the scenarios are
  verified by `ActivityTintTest`, `DataColorsTest` and the light and dark renders.
- 2026-12-21: Decisions recorded: badges option A, week bars option A. The dark renders show
  short soft bars apart from the empty stubs, so C (outlines) was not needed.
- 2026-12-22: Unit tests, detekt and lint pass. Flows on emulator-5554: 90 of 102 passed. The
  10 known Health Connect failures (fail on main too) and `food/barcode-link` and
  `food/barcode-offline-unknown` failed; those two need Open Food Facts and the emulator has
  no DNS (environment, not this change). The scenarios are checked by `ActivityTintTest`,
  `DataColorsTest` and the before/after renders. Report in
  `.agents/runs/0028-home-soft-tints/report.md` (not committed).
