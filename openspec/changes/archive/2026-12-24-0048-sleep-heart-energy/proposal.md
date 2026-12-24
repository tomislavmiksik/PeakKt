# 0048 Sleep, heart rate and energy detail

Ticket: [ticket.md](ticket.md) (TOM-155, second of two changes; builds on 0047)
Status: agreed (scenarios and decisions taken by the agent under Tomislav's standing instruction
(2026-12-22))

## Why

Home's Sleep, Heart rate, Burned and Active tiles still open a screen that says it isn't designed yet.

## What Changes

- Sleep: how long the night was, its stages when they were recorded, when it was, and a week's or month's
  average with the nights of 7 hours or more.
- Heart rate: the day's latest reading, and the lowest to the highest of each hour or day.
- Energy (from Burned and Active): the calories burned, at rest and active, and a week's or month's average.
- The "isn't designed yet" screen is gone.

## Out of Scope

- **Resting heart rate** (the board's first card): Peak doesn't have that permission, and a new one is
  Tomislav's decision.
- **Cardio zone and minutes in 120–140 bpm** (heart board), **active minutes and Workouts** (energy board):
  they come from workouts, which are on hold.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `health-details`: the three screens.
- `shared-ui`: the empty state's example is no longer the "isn't designed yet" screen.

## Impact

- Screens: three, in the layout of 0047; one removed. Data: reads only. Permissions, libraries and services:
  none new.
- Home's heart rate now reads the newest records first. Before, a day with more than 1,000 records gave the
  last of the first 1,000, not the latest.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22).

### Which day does a tile open on?

- Home's Sleep and Heart rate tiles show the latest of the last 24 hours, which in the morning can still be
  yesterday's.
- Decided: the detail opens on the day that number belongs to, so it shows the same number under its own
  date. The arrow leads on to today.

### Which sleep is a day's sleep?

- Decided: the last one that ended that day, from its start to its end, as on Home. So a nap in the
  afternoon replaces the night, on Home and here. Changing that means changing Home too.

### What does the heart rate chart show?

- Options: 1) the board's line through averages; 2) a bar from the lowest to the highest reading.
- Decided: 2, because the tiles name the lowest and the highest, and a line through averages shows neither.

### What about a day without recorded energy?

- Health Connect gives every day a total, from what a body burns at rest, even when no app recorded anything.
- Decided: such days count as days without data. Today alone shows the estimate, because Home's tile does,
  and says that it is one.

## Assumptions

- 7 hours is the board's line for a long night; Peak has no sleep goal.
- A week's heart rate is the average of its days' averages, so one day with many readings doesn't decide it.
- Average bedtime and wake-up are averages on the clock's face: 23:30 and 00:30 make midnight.
- Week and Month list their days on all three screens, though only the steps board has the list: the bars
  carry no numbers, and TalkBack reads the list.
- Times follow the phone's 12 or 24 hour clock, as elsewhere in Peak; Home's Sleep tile always uses 24 hours.
- Energy uses the activity colours of Home's tile, not the board's amber.
