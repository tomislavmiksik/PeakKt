# 0046 Weight and measurement history

Ticket: [ticket.md](ticket.md) (TOM-113, last of three changes; builds on 0045)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22))

## Why

Progress shows the latest numbers. To see how each week went, or to correct a measurement from another
day, the person has to step back day by day.

## What Changes

- The weight card opens Weight history: the chart, the average pace, the distance to the goal and when it
  would be reached at this pace, and a list of weeks with their average. A week opens to its weigh-ins.
- The measurements card opens Measurement history: one body part at a time with its chart and every
  entry. Tapping an entry changes or deletes it, with Undo.

## Out of Scope

- Changing or deleting weigh-ins from the history: many come from Health Connect, where deleting one is a
  different matter. A weigh-in is changed as today, by logging that day again.
- Body fat history.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress`: the two history screens.

## Impact

- Screens: two new ones, opened from Progress. Data: no schema change. Permissions, libraries and
  services: none.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which chart and ranges does weight history use?

- Options: 1) the board's: weekly points, 1M / 3M / 6M / All; 2) the chart and ranges Progress has now,
  1M / 3M / 1Y / All, chosen by Tomislav in change 0023 after the board was drawn.
- Decided: 2, so the same weight looks the same in both places. The weeks are in the list below.

### How exact is "At this pace"?

- The board says "late Feb". Decided: the month and year ("Feb 2027"), which reads right in Croatian too
  and doesn't promise more than a straight line can.

## Assumptions

- Weeks run Monday to Sunday with ISO numbers, in every language. A week's average is the average of its
  days, and its change is against the week before it in the list.
- Average pace is the change per week in the chosen range as a share of the weight it started from.
- "At this pace" reads "–" without a goal weight, when the weight moves away from it, and beyond 2 years.
- Measurement history opens on the first body part that has entries. Its text on where to measure is only
  on the board for the waist, so only the waist has it.
- Log weight on the history returns to Progress with New measurement open on today.
