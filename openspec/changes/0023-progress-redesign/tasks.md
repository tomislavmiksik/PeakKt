# Tasks: 0023 Progress redesign

## 0. Mock-up (before "go")

- [x] 0.1 New composables with sample data and previews only; render light and dark PNGs to
      `.agents/runs/0023-progress-redesign/mockup/`

## 1. Data and logic

- [ ] 1.1 `DataColors` tokens in `ui/theme` (light and dark) with `DataColorsTest` (contrast)
- [ ] 1.2 `WeightChartModel` (range, trend, ticks, goal placement, change, per week, summary)
      with `WeightChartModelTest`
- [ ] 1.3 `ProgressData` keeps the daily weigh-ins and each body part's history;
      `ProgressState.range` and `ProgressAction.SelectRange`; tests in `ProgressViewModelTest`
      and `ProgressModelsTest`
- [ ] 1.4 Update AGENTS.md's 2026-12-10 colour decision (dated 2026-12-20, Tomislav)

## 2. Screens

- [ ] 2.1 `WeightChart` (Canvas, axes, legend, scrubbing, empty and thin states, TalkBack) with
      previews for each state, light and dark, font scale
- [ ] 2.2 `WeightProgressCard` new layout (headline, latest weigh-in, range chips, chart,
      tinted tiles) with previews
- [ ] 2.3 `MeasurementsCard` rows with tinted marker and sparkline, with previews
- [ ] 2.4 Strings in `values` and `values-hr`; test IDs `progress-range-<1m|3m|1y|all>`,
      `progress-chart-selection`, `progress-chart-hint`, `progress-weight-tile-<change|per-week>-value`

## 3. Flows

- [ ] 3.1 `.maestro/progress/chart-ranges.yaml` and `.maestro/progress/chart-read-day.yaml`
- [ ] 3.2 Update 0017's flows only where the screen changed, each in its own commit with the reason

## 4. Changelog, checks and verification

- [ ] 4.1 Add a line to CHANGELOG.md under Unreleased, ending with TOM-104
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass
- [ ] 4.3 Verify on emulator-5554 (verify-change skill); link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-20: Spec written; mock-up rendered from previews before any feature code.
- 2026-12-20: Mock-up rendered with Roborazzi and Robolectric from a throwaway JVM test
  (`app/src/test/.../mockup/ProgressMockupTest.kt` and lines marked `MOCKUP-ONLY` in
  `app/build.gradle.kts`, not committed). The new composables (tokens, `WeightChartModel`,
  `WeightChart`, `Sparkline`, the reworked cards) are in the worktree uncommitted; after "go"
  they are finished, tested and committed by part, and the MOCKUP-ONLY lines are removed.
