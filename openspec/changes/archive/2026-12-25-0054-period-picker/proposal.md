# 0054 One date and period picker

Ticket: [ticket.md](ticket.md) (TOM-165)
Status: agreed (Tomislav's words and the lead's proposal shown to him; the rest by the agent under his standing
instruction (2026-12-22))

## Why

Each screen mixes a date bar with chips of its own, and on Progress the chips look unrelated to the date above them.

## What Changes

- One date bar on Progress, Weight history, Measurement history, Steps, Sleep, Heart rate, Energy and Nutrition: an
  arrow back, the day or period in words, an arrow forward. The arrows move by one whole period.
- Tapping the bar opens one dialog with the screen's period chips above the calendar. The chips leave the pages.
- Progress opens on the last three months. The weight card and the measurements card both follow the period.
- New measurement has its own day, today at first, picked in the same calendar.
- The histories can also end on an earlier day, as Progress can.
- The line above the weight chart no longer repeats the period. It only reads out the day the person taps.

## Out of Scope

- Photos and measurements logged together (TOM-166), and merging other duplicate composables (TOM-167, change 0055).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `shared-ui`: Date bar and Month calendar.
- `progress`: the cards, the chart, the sheet and both histories follow the bar.
- `health-details`: Detail layout.
- `nutrition`: Calendar of days with food logged.

## Impact

- No migration, permissions or libraries. `DateSwitcher`, `PeriodSwitcher`, `RangeChips`, `ChartRange`,
  `HistoryRange` and `DetailPeriod` become one bar, one dialog and one `Period`.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### What do the arrows do for All?

- Options: 1) off; 2) hidden.
- Decided: 1. There is no earlier or later "All", and an arrow that is off keeps the bar's shape.

### What does tapping a chip do?

- Options: 1) changes the period at once and leaves the dialog open; 2) changes it and closes the dialog.
- Decided: 1. The calendar then shows the period as a band, and the person can still pick its last day. Tapping a day
  closes the dialog.

### Is there a custom range?

- Options: 1) keep it on Progress, which has it today; 2) add it everywhere; 3) drop it.
- Decided: 1, as a fifth chip, Range. It replaces the Day | Range switch.

### What does "change" on the measurements card count from?

- Options: 1) the first entry of the period, as Change on the weight card and in the histories; 2) the entry before,
  as today.
- Decided: 1. Otherwise 3M and 1Y would show the same number. The value stays the latest one up to the period's end,
  also when the period has no entry.

### Which day does New measurement start on?

- Decided by Tomislav: today, also when Progress shows an earlier period. The "Last:" hints follow the picked day.

## Assumptions

- Weeks stay Monday to Sunday with their ISO number, and the calendar's rows start on the day the phone's language
  says, both as today. On a phone in American English a week is therefore a band over two rows.
- Steps, Sleep, Heart rate, Energy and a photo's date have no filled and empty circles: Peak doesn't know which days
  have data without reading them all from Health Connect.
