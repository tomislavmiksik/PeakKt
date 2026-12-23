# 0041 Maintenance measured from your food log and weigh-ins

Ticket: [ticket.md](ticket.md) (TOM-157; builds on 0038 and 0039)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22))

## Why

The formula knows a person's size and how active their day is, not what they really burn. A few
weeks of logged food and weigh-ins show that, so the calories Peak suggests can fit better.

## What Changes

- Your goal, opened from Profile (Goal and pace, or Recalculate from my goal), works from a
  maintenance that blends the formula with what the food log and weigh-ins show, once there are
  two counted weeks of them.
- "Why this number?" there gets a line saying whether the number comes from the formula or is
  measured, and over how many days. When it is measured, the steps have a row for it.
- The person saves the new number through the same screens as before. Nothing changes without Save.

## Out of Scope

- Telling the person that a new number is waiting: no card, badge or notification.
- Burned calories from Health Connect; the weekly weight advice (TOM-102), which stays as it is.
- Onboarding, which has no history.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `profile`: the measured maintenance in Your goal opened from Profile, and its explanation.
- `onboarding`: states that onboarding's numbers and sheet stay with the formula.

## Impact

- Screens: Your goal's "Why this number?" sheet, and the calories on Your goal.
- API: none. Data on the device: read only, no migration.
- Permissions, libraries and services: none new.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22). Reasons in
[design.md](design.md).

### How much of a new target is ignored?

- Options: the first week; the first two weeks.
- Decided: 7 days, then at least 14 counted days. Most of the water goes in the first week, and two
  weeks would mean no estimate for a month. Meanwhile the days before the change are used.
- Means: someone new to Peak sees a first estimate after 3 weeks of logging, not 2, because the
  first targets are a new target too.

### Which days count as logged?

- Options: any entry; only days with a plausible amount.
- Decided: a day under half of the formula's maintenance (at most 1,000 kcal) counts as not logged.
  It is most likely a half-logged day, which would make maintenance look too low.

### Blend and limits

- Decided: 20% measured at 14 counted days, rising evenly to 80% at 28. The measured number is kept
  within 30% of the formula's. The floor of 1,200 kcal stays.

### A row in the steps of "Why this number?"

- Options: the line alone; the line and a row with the kcal.
- Decided: both. Without the row, the steps wouldn't add up to the number they explain.

## Assumptions

- The line also shows with the formula in use, so the person learns that logging improves it.
- An own number typed on Your goal always wins; the sheet explains Peak's estimate next to it.

## Open Questions

None.
