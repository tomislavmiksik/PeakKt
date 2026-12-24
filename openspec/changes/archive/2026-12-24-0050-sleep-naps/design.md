# Design: 0050 Sleep naps

`SleepRule` (`core/domain`, pure) turns recorded sessions into days. `HealthConnectClient.sleepDays`
(`SleepReadings.kt`) reads the sessions and applies it, for Home and for the Sleep screen.

1. **Per app, then over all apps:** of overlapping sleeps keep one; then join sleeps with under an hour
   between them, and count the gap as awake. Per app first, so one app's split night is whole before it is
   compared with another app's single session.
2. **Day:** a sleep belongs to the day it ended on.
3. **Main sleep:** the longest (time asleep) of the day's sleeps that can be one; all others are naps. Any
   sleep can be one, except one with under 3 hours asleep that lies wholly between 6:00 and 22:00.

## Why this line between a nap and a short night

- Length alone fails: a 2 h night before an early flight is no nap. The hour alone fails too: a night worker
  sleeps 6 h from 9:00.
- 3 hours: naps rarely pass two sleep cycles (about 3 h), and a daytime main sleep is rarely shorter.
- Touching 22:00 to 6:00 is enough for a short sleep to be a night.
- Known misses: a night worker's day with under 3 h counts as a nap; an evening nap past 22:00 counts as the
  night when that day has no longer sleep.
- "Longest" applies after that check. So 2 h at night beats a 2.5 h nap, and Home never shows a nap.

## Reading

- Home reads yesterday and today and shows the later main sleep. `dayOnHome` uses the same function, so the
  tile and the screen can't differ.
- Health Connect finds sessions by their start. The read begins a day before the period and ends a day after
  it: a sleep from 22:00 to 23:50 that goes on at 0:20 belongs to the next day, in every period.

## Colour

`ColorFamily.bar` (default: the line colour) fills a detail chart's bars. Only the rose family sets it in
dark theme. Changing `color` itself would also dim icons, body fat's trend line and text on tiles.

| Test ID | What |
|---|---|
| `detail-nap-<n>`, `-value` | a nap's row on Day, and its length |
| `detail-part-<n>` | now also the legend under Energy's week and month |
