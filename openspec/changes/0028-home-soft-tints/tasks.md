# Tasks: 0028 Home: soft tinted icon badges, chips and week bars

## 0. Decisions

- [x] 0.1 Tomislav agrees to the scenarios and decides the badge size and the dark week bars
      (proposal, Decisions); set `Status: agreed`

## 1. Data and logic

- [ ] 1.1 Small functions for the tints: an exercise category's `ColorFamily` (null for Other)
      and a week day's bar colour role (neutral, soft, full), in `ui/home/components`
- [ ] 1.2 `ActivityTintTest` checks each category and each kind of day (future, empty, under
      the goal, at the goal); `./gradlew testDevDebugUnitTest` passes

## 2. Screens

- [ ] 2.1 `TodayTilesGrid`: soft circle badges (sleep, heart, activity for Burned and Active),
      previews in light, dark and font scale, default and no data
- [ ] 2.2 `WeightCard` and `RecentActivityCard`: circle badges in the weight and category tints;
      previews cover every category (add running, cycling and other to the default preview)
- [ ] 2.3 `ClimbCard` chip as an activity soft pill; `WeekChartCard` bars from 1.1
- [ ] 2.4 Render the Home previews before and after, light and dark, to
      `.agents/runs/0028-home-soft-tints/` with a throwaway test (never committed); show
      Tomislav at the first-screen check-in

## 3. Changelog, checks and verification

- [ ] 3.1 Add a line to CHANGELOG.md under Unreleased (Changed), ending with TOM-146
- [ ] 3.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass (JDK 21), then
      `./gradlew --stop`
- [ ] 3.3 Verify with the verify-change skill on emulator-5554 under the emulator lock: the
      existing Home flows still pass where Health Connect works (it is broken on
      emulator-5554 since 2026-12-21; ask Tomislav before wiping it), and the manual scenarios
      are checked on the renders and the device; link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-21: Spec written. No new strings. No flow can check colour, so the scenarios are
  verified by `ActivityTintTest`, `DataColorsTest` and the light and dark renders.
