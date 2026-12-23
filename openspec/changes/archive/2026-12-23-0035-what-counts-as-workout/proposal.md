# 0035 What counts as a workout

Ticket: [ticket.md](ticket.md) (TOM-130)
Status: agreed (the rule by Tomislav, 2026-12-22; the rest by the agent, see Decisions)

## Why

Phones and watches save every short walk to Health Connect as an exercise session. Peak counts
them all, so a walk to the shop looks like a workout on Home and hides the real ones.

## What Changes

- Home's Active tile and Recent activity count only workouts: every session the person logged
  (recorded on purpose or typed in), and sessions a phone or watch detected by itself from
  20 minutes up.
- Shorter detected sessions don't show on either. Steps, distance and calories still include them.

## Out of Scope

- The Activity tab (TOM-112) and training-day detection (TOM-101). They get the same workouts
  from `HealthConnectRepository.getExerciseSessions`.

## Capabilities

### Modified Capabilities

- `home`: adds "What counts as a workout".

## Impact

- Screens: Home's Active tile and Recent activity. No new texts or components.
- Data on the device: nothing new is stored.
- Permissions, libraries and services: none.

## Decisions

### Which sessions count?

- Options: the four in the ticket.
- Decided: 4, a mix, with 20 minutes as the minimum for detected sessions; exactly 20 minutes
  counts (Tomislav, 2026-12-22).

The next three were decided by the agent under Tomislav's standing instruction (2026-12-22).

### What if the app didn't say how the session was recorded?

- Options: count it always; treat it like a detected one.
- Decided: like a detected one, so it counts from 20 minutes. Nothing shows the person logged it.
- Means: a workout under 20 minutes from an app that doesn't say how it recorded it is not shown.

### Do short detected walks show anywhere?

- Options: greyed in Recent activity; hidden.
- Decided: hidden. Recent activity has three rows, and greyed walks would still push out workouts.

### Is the 20 minutes a setting?

- Options: a setting in Profile; fixed.
- Decided: fixed, one constant in the rule.

## Assumptions

- The rule is the same for every kind of exercise, not only walks, as the decision says.
- With only ignored sessions Home looks as on a day without workouts: "No workouts today" and
  "No workouts in the last 7 days. …". Both texts exist already and stay true.
- The spike on Tomislav's phone is not done: it needs the phone. It stays open as a check.
