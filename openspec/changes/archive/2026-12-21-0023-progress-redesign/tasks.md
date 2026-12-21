# Tasks: 0023 Progress redesign

## 0. Mock-up (before "go")

- [x] 0.1 New composables with sample data and previews only; render light and dark PNGs to
      `.agents/runs/0023-progress-redesign/mockup/`
- [x] 0.2 Revised mock-up (2026-12-21): softer dark tiles, date switcher, calendar dialog with
      Day and Range, labelled measurement charts; approved by Tomislav

## 1. Data and logic

- [x] 1.1 `DataColors` tokens and `ColorFamily.soft`/`onSoft` in `ui/theme` (light and dark) with
      `DataColorsTest` (contrast of `onContainer` on `container` and `onSoft` on `soft`)
- [x] 1.2 `WeightChartModel` (range, trend, ticks, goal placement, change, per week, summary)
      with `WeightChartModelTest`
- [x] 1.3 `ProgressData` keeps the daily weigh-ins and each body part's dated history
      (`LengthRow.history`); `ProgressState.range`, `date`, `customStart`; actions `SelectRange`,
      `SelectDate`, `SelectCustomRange`; data built as of `date`; New measurement saves to `date`;
      `loggedDays`; tests in `ProgressViewModelTest` and `ProgressModelsTest`
- [x] 1.5 `WeightChartModel.build(..., customStart)` and `isCustom`, with tests
- [x] 1.4 Update AGENTS.md's 2026-12-10 colour decision (dated 2026-12-20, Tomislav)

## 2. Screens

- [x] 2.1 `WeightChart` (Canvas, axes, legend, scrubbing, empty and thin states, TalkBack) with
      previews for each state, light and dark, font scale
- [x] 2.2 `WeightProgressCard` new layout (headline, latest weigh-in, range chips, chart,
      tinted tiles) with previews
- [x] 2.3 `MeasurementsCard` rows (pill name, value, change) that open a `MeasurementChart`, with
      previews; delete `Sparkline.kt`
- [x] 2.5 `DateSwitcher`, `MonthCalendar` and `MonthCalendarDialog` in `ui/base/components`
      with previews (day, range, dark, font scale); wired into `ProgressScreen` under the title
- [x] 2.6 New measurement sheet saves to the chosen day and says the day in its title
- [x] 2.4 Strings in `values` and `values-hr`; test IDs `progress-range-<1m|3m|1y|all>`,
      `progress-chart-selection`, `progress-chart-hint`, `progress-weight-tile-<change|per-week>-value`,
      `progress-date-*`, `calendar-*`, `progress-measurement-chart` (strings already added in
      the mock-up, check the Croatian wording with Tomislav)

## 3. Flows

- [x] 3.1 `.maestro/progress/chart-ranges.yaml`, `chart-read-day.yaml`, `measurement-chart.yaml`,
      `log-past-day.yaml`, `chart-custom-range.yaml`, `calendar-pick-day.yaml`
- [x] 3.2 Update 0017's flows only where the screen changed, each in its own commit with the reason

## 4. Changelog, checks and verification

- [x] 4.1 Add a line to CHANGELOG.md under Unreleased, ending with TOM-104
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass
- [x] 4.3 Verify on emulator-5554 (verify-change skill); link the report under Notes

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
- 2026-12-21: Design settled with Tomislav (see proposal, Decisions). The mock-up code now also
  has `ui/base/components/DateSwitcher.kt` and `ui/progress/components/MeasurementChart.kt`,
  uncommitted like the rest. Mock-up PNGs 01 to 11 in the run folder. Implementation handed to
  a separate session.
- 2026-12-21: verified, report in `.agents/runs/0023-progress-redesign/report.md` (not committed):
  all 14 Progress flows pass; 10 other flows fail on the emulator's Health Connect grants, the
  same on main.
