# Design: 0023 Progress redesign

## Chart model (pure Kotlin, unit-tested)

`WeightChartModel.build(daily: SortedMap<LocalDate, Double>, today, range, goalKg)` returns:

- `points`: the weigh-ins in the range (day, kg);
- `trend`: for each of those days, `WeightTrend.weekAverage(daily, day)` (it looks back 7
  days, also before the range's start, so the line doesn't jump at the left edge);
- `yTicks`: 3 to 5 "nice" values (steps of 0.5, 1, 2, 5, 10 kg, or the same in lb after
  conversion) covering the points, the trend and the goal when it is drawn;
- `xTicks`: dates for the labels: weekly for 1M, every 2 weeks or monthly for 3M, every 2 to
  3 months for 1Y, spread evenly over All;
- `goal`: drawn, off-scale below, off-scale above, or none (proposal, Assumptions);
- `changeKg`, `perWeekKg`: null unless two weigh-in days at least 7 days apart;
- `summary`: the TalkBack text's numbers (first, last, lowest, highest, goal).

`ProgressData.weight` keeps the daily map so the screen can switch ranges without reloading;
the ViewModel holds `range` in `ProgressState` and rebuilds the chart model on
`ProgressAction.SelectRange`.

## Drawing (`ui/progress/components/WeightChart.kt`)

- One `Canvas` with `fillMaxWidth().aspectRatio(…)` (no fixed size), axis labels drawn with
  `rememberTextMeasurer()` in `labelSmall`, `onSurfaceVariant`.
- Grid: `outlineVariant` at low alpha; trend: `data.weight.color`, round caps, monotone cubic
  (Fritsch–Carlson) so the curve never overshoots between points; a vertical gradient under it
  from `data.weight.color` at low alpha to transparent; points: `data.weight.color` at ~35 %;
  goal: dashed `data.goal.color` with its value at the right edge.
- Interaction: `pointerInput` with `detectTapGestures` and `detectHorizontalDragGestures`;
  the nearest point by x. The selection is UI state (`rememberSaveable` index by date), not
  in the ViewModel.
- Semantics: `contentDescription` = the summary; the drawing itself has no focusable children.

## Tokens (`ui/theme`)

`ExtendedColorScheme` gains `data: DataColors` with `ColorFamily` values for weight, bodyFat,
measurements, goal, activity, sleep, heart, protein, carbs and fat; read as
`PeakTheme.extendedColors.data.weight`. New palettes: rose (body fat, heart) and lavender
(goal); weight and activity reuse primary, measurements and sleep reuse tertiary, protein,
carbs and fat the macro families. `DataColorsTest` checks 4.5:1 for `onContainer` on
`container` in both themes.

## Room for the date switcher

The later change inserts its ◀ date ▶ row between `ScreenHeader` and the list. Nothing here
depends on it; the ranges count back from today until that change says otherwise.
