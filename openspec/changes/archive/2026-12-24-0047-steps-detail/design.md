# Design: 0047 Steps detail

- `HealthDetailRoute(metric)` replaces `PlaceholderRoute(Steps)`. One screen and one ViewModel serve all four
  numbers; `HealthMetric` says which.
- `HealthDetailRepository` is new, next to `HealthConnectRepository`, which is at its size limit. It reads
  aggregates, so steps two apps counted aren't added twice:
  - a day: one total from midnight to midnight (or now), as Home reads it, so the numbers match;
  - its hours: one-hour slices from midnight, 23 or 25 of them when the clocks change;
  - a week or month: one-day slices of local time, so such a day is one slice too.
  A slice without data has no value, which is not the same as zero.
- `DetailPeriod.range(day)` gives the days a period covers. Switching Day, Week and Month keeps the day.
- One load at a time: a new one cancels the last and raises a generation number, and a result with an older
  number is dropped. Changing the period shows a skeleton, so an old number never stands under a new date.
  Coming back to the screen reloads without a skeleton.
- Reads throw. The ViewModel turns that into the error state with Retry.
- The chart is one Canvas with one text for TalkBack; the days below it carry each day's number.

| Test ID | What |
|---|---|
| `detail-title`, `detail-back` | header |
| `detail-period-0`, `-1`, `-2` | Day, Week, Month |
| `detail-previous`, `detail-range`, `detail-next` | the arrows and the period's name |
| `detail-loading` | the skeleton |
| `detail-value`, `detail-caption` | the big number and the line under it |
| `detail-chart` | the chart |
| `detail-tile-0`, `-1`, `-2` | the tiles' values |
| `detail-day-<date>`, `-value`, `-goal` | a day in the list |
| `detail-empty` | no data in the period |
| `detail-history-note`, `detail-history-allow` | data from before Peak was connected |
