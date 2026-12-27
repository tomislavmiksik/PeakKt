# Design: 0062 Photo days in Measurement history, and the nearest weight

- `WeightTrend.nearest` is the one lookup: the day with a value nearest to a day, within a reach, the earlier of two as
  near. The opened photo and Compare's weight use it with 7 days, Compare's waist with 14.
- `PhotoComparison` has a `PhotoChange` each for weight and waist: the change, the photos' days without an entry, and which
  weigh-ins stand in for a photo's day. "The same weigh-in" means that the same days are behind both numbers.
- `MeasurementHistoryState.rows` merges the entries and the photo days by date, so a day is one row. `entries`, which the
  chart, the first entry and the change use, is untouched.
- In a row without a value the mark is a plain icon and the whole row opens the photos: one target, one stop for TalkBack.
- The nearest weight's tile takes the whole width, and Compare's lines are under the tiles (`InfoNote`): in a third of the
  width "Approximate" breaks inside the word at font size 2.0.

| Test ID | What |
|---|---|
| `measurement-entry-<day>` without `-value` | a day with only photos |
| `photo-day-weight`, `photo-day-weight-note` | the nearest weight and "Approximate, from …" |
| `compare-weight-note`, `compare-waist-note` | the lines under Compare's tiles |
