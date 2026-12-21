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

## Soft tiles in dark theme

`ColorFamily` gains `soft` and `onSoft`, defaulting to `container` and `onContainer`; the dark
data families set `soft` to about 17 % of the line colour over the dark card
(`primarySoftDark` and friends in `Color.kt`) and `onSoft` to the line colour. Tiles, the
selected range chip, measurement names and logged calendar days use `soft`/`onSoft`.

## Date switcher and calendar (`ui/base/components/DateSwitcher.kt`)

- `DateSwitcher(date, today, onDateChange, onOpenCalendar, tag)`: a full-width pill on
  `surfaceContainerLowest`; test IDs `<tag>-date-previous`, `<tag>-date`, `<tag>-date-next`.
- `MonthCalendarDialog(selected, today, loggedDays, onSelect, onDismiss, onSelectRange?)`: a
  `Dialog` (with `testTagsAsResourceId`) around `MonthCalendar`, which holds no window so
  previews can draw it. The Day | Range switch shows only when `onSelectRange` is given. Range
  state (start, end) is `rememberSaveable` in the dialog; the first tap sets the start, the second
  the end (swapped if earlier), a third starts over.
- Day cells: `weight(1f).aspectRatio(1f)`, circles; the range band is one pill per week row in
  `secondaryContainer` with ends rounded at the range's ends and the row's edges. The week starts
  on the locale's first day (`WeekFields.of(locale)`).
- Test IDs: `calendar`, `calendar-previous`, `calendar-month`, `calendar-next`,
  `calendar-day-<n>`, `calendar-mode-<day|range>`, `calendar-range`, `calendar-today`,
  `calendar-close`, `calendar-clear`, `calendar-apply`.

## Chosen day on Progress

`ProgressState.date` (today by default) and `ProgressState.customStart` (a picked range's first
day, or null). `ProgressAction.SelectDate(date)`, `SelectCustomRange(start, end)` (sets `date` to
`end`), and `SelectRange` clears `customStart`. The data is built from the measurements up to
`date` (`buildProgress(measurements.filter { it.date <= date }, date, goal)`), and the chart from
`WeightChartModel.build(daily, date, range, unit, goal, customStart)`; `isCustom` leaves every
chip unselected. `loggedDays` for the calendar is the set of days with any weight, body fat or
length entry. The New measurement sheet saves to `date` (its title says the day when it isn't
today).

## Measurement chart (`ui/progress/components/MeasurementChart.kt`)

`LengthRow.history: Map<LocalDate, Double>` (cm) replaces `historyCm`. One `Canvas` with
`fillMaxWidth().aspectRatio(2.6f)`: straight lines in `data.measurements.color`, points, each
value above its point in `labelMedium` `onSoft`, its day below in `labelSmall`, a baseline in
`outlineVariant`; labels are clamped inside the canvas. More than six entries: only the first,
last, lowest and highest get labels. TalkBack reads "Waist: 99.0 cm on 7 Nov to 94.0 cm on
19 Dec". The open row is `rememberSaveable` in `MeasurementsCard`; test ID
`progress-measurement-chart`. `Sparkline.kt` is deleted.
