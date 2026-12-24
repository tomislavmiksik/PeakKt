# 0052 Sleep tile says Yesterday

Ticket: [ticket.md](ticket.md) (TOM-169)
Status: agreed (the label: Tomislav, 2026-12-24; the rest by the agent under his standing instruction (2026-12-22))

## Why

When last night wasn't recorded, Home's Sleep tile shows the night before as if it were last night's.

## What Changes

- When the sleep on Home's tile ended yesterday, the tile says "Yesterday" ("Jučer") above its times.
- With large text, the small line of Home's four tiles wraps instead of being cut off, and tiles next to each
  other are equally tall.

## Out of Scope

- Which sleep Home shows (0050).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `health-details`: the Sleep detail requirement, which covers Home's Sleep tile.

## Impact

- Home's tiles only. No stored data, permissions, libraries or new strings.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Where does "Yesterday" go?

- Options: 1) before the times, "Yesterday 23:00 – 06:30"; 2) on its own line above them.
- Decided: 2. Option 1 reads as "from yesterday 23:00", which is also true of last night's sleep, and it doesn't
  fit the half-width tile with large text.

## Assumptions

- "Yesterday" is the day the sleep ended, as on the Sleep screen.
- The day is Home's own, the one its steps and header use. It changes when Home is opened or refreshed after
  midnight.
