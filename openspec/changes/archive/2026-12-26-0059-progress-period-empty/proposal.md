# 0059 Progress says when only the period is empty, and remembers it

Ticket: [ticket.md](ticket.md) (TOM-171)
Status: agreed (the ticket; the rest decided by the agent under Tomislav's standing instruction (2026-12-22))

## Why

Going back to a period before the first weigh-in reads "No weigh-ins yet", as if nothing was ever logged. And
Progress jumps back to the last three months whenever Android ended Peak in the background, while the history screens
come back as they were.

## What Changes

- The weight card and Weight history say "No weigh-ins in this period." when the period ends before the first weigh-in.
- The Measurements card says "No measurements in this period." in the same case.
- "No weigh-ins yet" and "No measurements yet" stay for when there are none at all.
- Progress comes back on its period after Android ended Peak in the background.

## Out of Scope

- Measurement history: it already tells "No entries in this range." from "No entries for this body part yet."
- The text on the chart when a period after the first weigh-in has none ("No weigh-ins on these days").

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress`: the empty cards, and the remembered period.

## Impact

- Two new strings. No stored data, migration, permissions or libraries.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### What does a remembered period that ended today do on a later day?

- Options: 1) it ends on the new today; 2) it stays on the day it ended.
- Decided: 1, as the histories do. A period that ended on an earlier day stays on that day. A picked range that ended
  today keeps its first day and grows, as it already does when the day turns while Peak is open.

### Does the button stay in an empty period?

- Options: 1) keep Log weight and Add measurements; 2) hide them.
- Decided: 1. That is how the cards are today; the sheet opens on today, where the entry belongs.

## Assumptions

- The advice to weigh in the morning is left out of the new text: someone with weigh-ins has read it.
- "Remembers" means after Android ends Peak in the background, as for the histories. Closing Peak from the recent apps
  starts Progress on the last three months again.
