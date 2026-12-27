# 0063 Swipe between months in the calendar

Ticket: [ticket.md](ticket.md) (TOM-175)
Status: agreed (Tomislav, 2026-12-26; the rest decided by the agent under his standing instruction (2026-12-22))

## Why

Only two small arrows change the month in the calendar. People expect to swipe a month.

## What Changes

- Swiping left on the month shows the next month, swiping right the previous one, and the month follows the finger.
- It stops at the current month. The arrows stay and do the same as before, now with the month sliding over.
- The calendar always has room for six weeks, so the dialog keeps its height from month to month.

## Out of Scope

- Swiping on the month's name, the weekdays or the period chips.
- Jumping to a year.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `shared-ui`: Changing the month in the calendar (new requirement).

## Impact

- Every screen with a date: Progress, the histories, Photos, Nutrition, the detail screens and the measurement form.
- No stored data, permissions, libraries or strings.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### How does the dialog cope with months of four to six weeks?

- Options: 1) always leave room for six weeks; 2) grow and shrink with the month.
- Decided: 1. The dialog is centred, so with 2 the arrows and the days move while someone swipes or taps. It leaves one
  empty row under most months.

## Assumptions

- The calendar goes back to January of year 1, so nobody meets its start.
