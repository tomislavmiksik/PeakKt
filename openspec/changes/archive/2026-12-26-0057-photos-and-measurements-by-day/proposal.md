# 0057 Photos and measurements of a day together

Ticket: [ticket.md](ticket.md) (TOM-166, part 2 of 2; builds on change 0056)
Status: agreed (Tomislav's words and the lead's proposal shown to him; the rest by the agent under his standing
instruction (2026-12-22))

## Why

A photo, the weight and the measurements of one morning belong together, but each shows on a screen of its own.

## What Changes

- An opened photo has "On this day" under its date: the weight, body fat and measurements of that day, and the day's
  other photos. Tapping one of those opens it in the same place.
- Weight history marks the weeks with photos, and in an opened week the days. Measurement history marks its entries.
  Tapping the mark opens the day's photos over the history.
- When a photo's date changes, it shows the new day's values at once.

## Out of Scope

- AI alignment (TOM-156).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress-photos`: The day of an opened photo (new requirement).
- `progress`: Photos on the histories (new requirement).

## Impact

- No migration, permissions or libraries. The date is the link.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which values does a photo show?

- Options: 1) only what was logged on its day; 2) the nearest entry, as Compare does.
- Decided: 1. Photos and measurements are linked by day. A value from another day would need its date next to it.

### How do the histories open photos?

- Options: 1) a small button on the day's row, which opens the photo over the history; 2) go to the Photos tab.
- Decided: 1. Back returns to the same place in the history. In Measurement history a tap on the row still changes the
  entry.

### What about a day with photos and no weigh-in or measurement?

- Options: 1) it isn't in the histories; 2) a row with "–".
- Decided: 1. The histories list weigh-ins and measurements, and Photos has every photo.

## Assumptions

- A history opens the day's Front photo first, else Side, else Back.
- Looking at another photo of the day doesn't change the side the Photos tab shows.
