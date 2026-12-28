# 0067 Measurement history with only photos

Ticket: [ticket.md](ticket.md) (TOM-178)
Status: agreed (Tomislav, 2026-12-27; the rest decided by the agent under his standing instruction (2026-12-22))

## Why

Measurement history lists days with only photos, but its button waits for a body measurement. Someone who only takes
photos can't get there.

## What Changes

- With a progress photo on any day, the Measurements card on Progress shows Measurement history under Add measurements,
  also without a body measurement.
- With neither, the button stays hidden. It goes away again with the last photo.

## Out of Scope

- The words of the empty card, and Measurement history itself.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress`: Measurement history.

## Impact

- One screen. No stored data, permissions, libraries or strings.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which photos count when the date bar shows an earlier period?

- Options: 1) all of them, whatever the period; 2) only those up to the period's last day, as body measurements do.
- Decided: 1, as the ticket's "at least one photo". Measurement history has a period of its own and opens on All, so the
  photo's day is in it. This also goes for "No measurements in this period": with a photo the button shows there too.

### Where does the button go on the empty card?

- Options: 1) under Add measurements; 2) beside it.
- Decided: 1. It is where the button is on the full card, and two buttons beside each other don't fit in Croatian or
  with large text. Add measurements keeps its outline, so it stays the first thing to do.

## Assumptions

- When the photos can't be read, the button is as without photos. The Photos tab shows the error with Retry.
- "Your progress starts here", which shows while nothing at all is logged, stays without the button. Onboarding always
  saves a weigh-in, so nobody has photos there.

## Open Questions

- Without photos, "No measurements in this period." still hides the button, as today, though there are later
  measurements. Should it show there too? (For Tomislav.)
