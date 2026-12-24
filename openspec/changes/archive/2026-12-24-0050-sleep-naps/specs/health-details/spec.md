## MODIFIED Requirements

### Requirement: Sleep detail

Sleep SHALL show a day's main sleep: the time asleep, bedtime, wake-up and time in bed, and its stages when an
app recorded them. A week or month SHALL show the average time asleep, bedtime and wake-up over the days with a
main sleep, and how many were 7 hours or longer. Home's tile SHALL show the same number: today's main sleep, or
yesterday's when today has none. Time recorded as awake SHALL NOT count as asleep.

#### Scenario: Last night with its stages

- **GIVEN** sleep from 23:00 to 00:05 today in Health Connect: 20 min deep, 30 min light, 10 min REM and
  5 min awake
- **WHEN** the person taps Home's Sleep tile, which reads "1 h 00 min"
- **THEN** Sleep opens on Today with 1 h 00 min, the four stages with their minutes, bedtime 23:00, woke up
  00:05 and time in bed 1 h 5 min
- **VERIFY** flow `.maestro/health-details/sleep-day.yaml`

#### Scenario: The tile's sleep opens on its own day

- **GIVEN** 30 minutes of sleep yesterday evening and none that ended today, so Home shows yesterday's
- **WHEN** the person taps Home's Sleep tile
- **THEN** Sleep opens on Yesterday with the tile's 0 h 30 min
- **AND WHEN** they tap the arrow to the later day, Today says there is no data
- **VERIFY** flow `.maestro/health-details/sleep-yesterday.yaml`

#### Scenario: A week of nights

- **GIVEN** last week's sleep: 7 h 30 that ended on Monday, 6 h on Tuesday and 8 h on Thursday, without stages
- **WHEN** the person opens last week in Sleep
- **THEN** the average is 7 h 10 min over 3 nights, average bedtime 23:00, wake-up 06:10, and 2 of 3 nights
  were 7 hours or longer
- **AND** the list has those three days only; Tuesday opens with 6 h 00 min, no stages, and 6 h 0 min in bed
- **VERIFY** flow `.maestro/health-details/sleep-week.yaml`

### Requirement: Heart rate detail

Heart rate SHALL show a day's latest reading with its time, the day's average, lowest and highest, and the
lowest to highest of each hour. A week or month SHALL show the average of its days, the lowest and highest,
and how many days have data. It SHALL NOT show a resting heart rate, which Peak can't read.

#### Scenario: The latest reading, and the day's lowest and highest

- **GIVEN** readings of 70, 52, 148 and 66 bpm today, in that order
- **WHEN** the person taps Home's Heart rate tile, which reads 66 bpm
- **THEN** Heart rate opens on Today with 66 bpm and its time, average 84, lowest 52 and highest 148
- **VERIFY** flow `.maestro/health-details/heart-day.yaml`

#### Scenario: A week of heart rate

- **GIVEN** last week's readings: 60 and 100 bpm on Monday, 50 and 70 on Wednesday
- **WHEN** the person opens last week in Heart rate
- **THEN** the average is 70 bpm over 2 days, lowest 50, highest 100, and 2 of 7 days have data
- **AND** Monday reads 80 bpm, 60 – 100
- **VERIFY** flow `.maestro/health-details/heart-week.yaml`

#### Scenario: Softer bars in dark theme

- **GIVEN** dark theme and readings on several days
- **WHEN** the person opens a week in Heart rate
- **THEN** the bars are a muted pink, darker than the pink of the tiles' text, and still stand out from the card
- **AND** body fat's line and the heart icons keep their colour
- **VERIFY** manual (Maestro can't read colours; screenshots in the report); contrast by `DataColorsTest`

### Requirement: Energy detail

Energy SHALL show the calories burned in a day, split into at rest and active when both are known. A week or
month SHALL show the average over the days for which an app recorded energy, and name the two colours of its bars. Health Connect's own estimate for
a day without records SHALL only show for today, and SHALL be named as an estimate.

#### Scenario: A week of energy, and a day split into at rest and active

- **GIVEN** last week's energy: 2,140 kcal with 620 active on Monday, 2,400 with 500 active on Wednesday
- **WHEN** the person opens last week in Energy from Home's Burned tile
- **THEN** the average is 2,270 kcal a day over 2 days, with 560 active a day, the highest day 2,400 and
  4,540 in total, and the other days aren't in the list
- **AND** a legend under the chart names At rest and Active, as on Day
- **AND WHEN** they tap Monday, it shows 2,140 kcal: 1,520 at rest, 620 active, 29% active
- **VERIFY** flow `.maestro/health-details/energy-week.yaml`

#### Scenario: No app recorded energy

- **GIVEN** no energy in Health Connect, which still gives today a total
- **WHEN** the person opens Energy from Home's Burned tile
- **THEN** it shows that total as an estimate at rest, and says that no app recorded energy
- **AND** yesterday says there is no data
- **VERIFY** flow `.maestro/health-details/energy-estimate.yaml`

## ADDED Requirements

### Requirement: Naps

Day SHALL list each nap with its times and length, and a week's or month's day SHALL mention its naps. Naps
SHALL NOT count in the big number, the averages or the nights of 7 hours, and Home SHALL NOT show one.

#### Scenario: A night and an afternoon nap

- **GIVEN** sleep yesterday from 23:00 to 06:30 and from 17:00 to 17:40, and none that ended today
- **WHEN** the person taps Home's Sleep tile, which reads "7 h 30 min"
- **THEN** Sleep opens on Yesterday with 7 h 30 min, bedtime 23:00 and woke up 06:30
- **AND** under Naps there is one entry, 17:00 – 17:40, with 40 min
- **VERIFY** flow `.maestro/health-details/sleep-nap.yaml`

#### Scenario: Only a nap today

- **GIVEN** a main sleep that ended yesterday, and today only a nap in the afternoon
- **WHEN** Home shows
- **THEN** the Sleep tile shows yesterday's main sleep, and opens Sleep on Yesterday
- **AND** Today shows the nap without a big number
- **VERIFY** manual (Health Connect refuses times to come, so a flow could only run it in the afternoon);
  checked by hand and by `HealthDetailMetricsTest`

### Requirement: Which sleep is the main one

A day's main sleep SHALL be the longest that ended that day; the others are naps. A sleep with under 3 hours
asleep, wholly between 6:00 and 22:00, SHALL always be a nap. Overlapping recordings SHALL count once. Sleeps
with under an hour between them SHALL be one, with the gap as time awake.

#### Scenario: A week with naps, a night recorded twice and a split night

- **GIVEN** last week: Monday 23:00 – 06:00 and again 23:05 – 06:05, Tuesday 23:00 – 02:00 and 02:30 – 07:00,
  Wednesday only 14:00 – 15:00, Thursday 23:00 – 07:00 with naps 13:00 – 13:30 and 18:00 – 18:40
- **WHEN** the person opens last week in Sleep
- **THEN** the average is 7 h 30 min over 3 nights, and 3 of 3 were 7 hours or longer
- **AND** Thursday reads 8 h 0 min and mentions 2 naps of 1 h 10 min, Wednesday reads "–" with 1 nap of
  1 h 0 min, Tuesday 7 h 30 min and Monday 7 h 0 min, both without a nap
- **AND WHEN** they tap Wednesday, it shows the nap without a big number
- **VERIFY** flow `.maestro/health-details/sleep-nap-week.yaml`

#### Scenario: Someone who sleeps in the daytime

- **GIVEN** a night worker's sleep from 09:00 to 15:00, and a nap from 19:00 to 19:30
- **WHEN** Home and Sleep show that day
- **THEN** the main sleep is 6 h 00 min and the nap is listed under it
- **VERIFY** manual (needs no other data than the flows' nights); checked by `SleepRuleTest`
