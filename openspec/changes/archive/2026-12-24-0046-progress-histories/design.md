# Design: 0046 Weight and measurement history

- Routes `WeightHistoryRoute` and `MeasurementHistoryRoute`, opened by a text button at the foot of each
  card on Progress; the Progress tab stays selected.
- `WeightHistory` (plain Kotlin) groups weigh-ins into ISO weeks and works out pace and goal date from
  `WeightChartModel`, so its numbers agree with Progress's tiles.
- `MeasurementRepository.deleteLength` deletes Peak's own entry of a body length and returns what Undo
  needs; `undo` now also puts back an entry that no longer exists. Body lengths aren't in Health Connect,
  so nothing is written there.
- The entry dialog uses `MeasurementForm`, so the ranges are those of New measurement.
- Log weight sets a flag that Progress takes, as Home's weight card does for scrolling to the top.

| Test ID | What |
|---|---|
| `progress-weight-history`, `progress-measurements-history` | the buttons on the cards |
| `weight-history-average`, `-change`, `-pace`, `-to-goal`, `-goal-date`, `-log` | the card's values, Log weight |
| `weight-week-<year>-<week>`, `-average`, `-change`, `-info` | a week |
| `weight-day-<date>` | a weigh-in in an open week |
| `measurement-part-<type>`, `measurement-range-3m`, `-6m`, `-all` | the chips |
| `measurement-history-latest`, `-change`, `-note`, `-empty` | the card's values |
| `measurement-entry-<date>`, `-value` | an entry |
| `measurement-edit-value`, `-save`, `-delete`, `-cancel` | the entry dialog |
