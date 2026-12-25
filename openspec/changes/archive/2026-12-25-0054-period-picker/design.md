# Design: 0054 One date and period picker

- `Period` and `PeriodSelection` (`core/domain/model`) hold what the bar shows: a kind of period, the day it is around
  or ends on, and the first day of a custom range. They work out the days, the earlier and the later one. Every
  view model takes one action, `SelectPeriod(PeriodSelection)`.
- `PeriodPicker` (`ui/base/components`) is the bar with its dialog. A screen passes its selection, its chips and the
  days with entries. `DayPicker` is a button for a day in a sheet, with the same dialog and no chips.
- Forward is off when the period reaches today. A step forward never goes past today.
- 1M to 1Y are counted back from their last day, so each step shares one day with the period before it.
- The bar is as before on its test IDs `<screen>-date`, `-date-previous` and `-date-next`; the detail screens now use
  them too. The text is `<screen>-date-text`.

| Test ID | What |
|---|---|
| `detail-date`, `history-date` | the bar on the detail and the history screens |
| `calendar-period-day`, `-week`, `-month`, `-1m`, `-3m`, `-6m`, `-1y`, `-all`, `-custom` | the chips in the dialog |
| `measurement-date`, `measurement-date-value` | the day in New measurement |
