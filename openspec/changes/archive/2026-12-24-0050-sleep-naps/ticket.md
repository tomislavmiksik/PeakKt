# Ticket

Source: Linear [TOM-168](https://linear.app/tomislav/issue/TOM-168) "Sleep: naps as their own entry, plus
three detail screen touch-ups".

Tomislav, 2026-12-24, after TOM-155: "The nap shouldn't replace no, it should be a different entry I guess,
but the home screen should show the main sleep". On the three touch-ups below: "I'm fine with the minor
changes you proposed".

**Today:** a day's sleep is the last session that ended that day, so an afternoon nap replaces the night, on
Home (`LatestReadings.latestSleep`) and on the Sleep screen (`HealthDetailRepositoryImpl`,
`maxBy { endTime }`).

## Naps (decided)

- Home shows the main sleep, never a nap instead of it.
- On the Sleep screen, a nap is its own entry on its day, next to the main sleep.

**How (agent's proposal):**

- The main sleep is the day's longest one; every other sleep that ended that day is a nap.
- One rule in one place, used by Home and the Sleep screen.
- The big number, the averages, bedtime and wake-up, and "Nights 7 h+" use the main sleep only. Day lists each
  nap with its times and length; Week and Month's day rows mention it.
- The same night recorded by two apps (overlapping sessions) is not a nap: count it once.
- A night split by a short time awake (under an hour between the sessions) stays one sleep, with the gap
  counted as awake.
- Before the night's sleep is in, for example after only a nap today, Home keeps showing the last main sleep
  instead of the nap.

## Touch-ups (decided)

- Heart rate bars: a softer pink in dark theme.
- Sleep's big number is the time asleep, not the time in bed, and Home's tile shows the same number. A session
  without stages keeps its whole length.
- Energy in Week and Month gets the "At rest / Active" legend that Day has.

## Not included

Resting heart rate: Tomislav, 2026-12-24, "Let's leave resting HR out of it". No new permission.

## Done when

- A night plus an afternoon nap shows the night on Home and on Sleep, with the nap listed separately.
- Home and the Sleep screen show the same number.
- Unit tests for two apps, a split night, a nap only, and sessions without stages; flows with seeded data;
  Croatian for every new text.
