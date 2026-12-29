# 0069 Measurement history's dates with photo days

Ticket: [ticket.md](ticket.md) (TOM-179)
Status: agreed (Tomislav, 2026-12-28; the rest decided by the agent under his standing instruction (2026-12-22))

## Why

Measurement history lists days with only photos, but its date bar counts from the first body measurement. With only
photos it reads "Today" above a list of earlier days.

## What Changes

- On All, Measurement history's date bar starts on the first day in the list: the chosen body part's first entry or the
  first day with a photo, whichever is earlier. The band in the calendar starts there too.

## Out of Scope

- Marking photo days in the calendar. Every past month can be reached there already.
- Weight history and Progress: their dates stay as they are, as they list no photo days.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress`: the dates of Measurement history.

## Impact

- One screen. No stored data, permissions, libraries or strings.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Where does All start with measurements and an older photo day?

- Options: 1) on the older photo day; 2) on the first measurement, as now.
- Decided: 1. The photo day is in the list, so with 2 it would lie outside the dates above it. The "first entry" mark, the
  chart and the change still count entries only.

### Where does All start when the chosen body part has no entries but others do?

- Options: 1) on the first photo day; 2) on the first entry of any body part.
- Decided: 1. The list shows only the chosen part's entries and the photo days, and the dates already differ from one
  part to the next. Without photos there is no date bar on such a part, as now.

## Assumptions

- When the last day is moved to before the first listed day, the bar reads that one day and the list is empty, as now.
- When the photos can't be read, the dates are as without photos.
