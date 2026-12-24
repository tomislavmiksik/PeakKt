# 0050 Sleep: naps as their own entry, and touch-ups

Ticket: [ticket.md](ticket.md) (TOM-168)
Status: agreed (naps and touch-ups decided by Tomislav, 2026-12-24; the rest by the agent under his standing
instruction (2026-12-22))

## Why

An afternoon nap replaces the night on Home and on the Sleep screen.

## What Changes

- Home's Sleep tile shows the main sleep, never a nap.
- Sleep's Day lists naps under the main sleep. Week and Month mention them on their day, and leave them out of
  averages, bedtime, wake-up and "Nights 7 h+".
- Sleep's number, there and on Home, is the time asleep. Day's third tile is now the time in bed.
- Heart rate's bars are a softer pink in dark theme.
- Energy's Week and Month name their two colours, as Day does.

## Out of Scope

- Resting heart rate (Tomislav, 2026-12-24).
- A setting for when someone sleeps, or marking a sleep as a nap by hand.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `health-details`: which sleep is a day's, naps, time asleep, the energy legend, the heart rate bars.

## Impact

- One new rule, `SleepRule` in `core/domain`, for Home and the Sleep screen. Reads only; no permissions,
  libraries or stored data.

## Decisions

Decided by Tomislav, 2026-12-24: Home shows the main sleep; a nap is its own entry on its day; the three
touch-ups; no resting heart rate. The rest was decided by the agent under Tomislav's standing instruction
(2026-12-22).

### When is a day's only sleep a nap?

- Options: 1) never, the longest always counts as the night; 2) when it is short; 3) when it is short and in
  the daytime.
- Decided: 3. A sleep with under 3 hours asleep that lies wholly between 6:00 and 22:00 is a nap, even when it
  is the day's only one. A short night (4 h, or 2 h at 3:00) and a night worker's sleep in the daytime stay a
  main sleep. Reasons in `design.md`.

### How far back does Home look?

- Options: 1) 24 hours, as before; 2) today's main sleep, or else yesterday's.
- Decided: 2. After only a nap today, last night's missing sleep would otherwise leave the tile empty.
- Means: when a night wasn't recorded, Home shows the night before it for the day. A tap opens it under
  "Yesterday".

### Which of two apps' recordings of a night counts?

- Decided: the one with stages, if it covers at least half of the longest one; otherwise the longest.

### What replaces Day's "Asleep" tile?

- Decided: "Time in bed", from bedtime to waking up. Without stages it equals the big number.

## Assumptions

- Recorded time awake is taken off also when the app recorded no other stages.
- A day with only a nap shows its nap and no big number, and "–" in a week's list.
