# health-details Specification

## Purpose

The screens behind Home's Health Connect numbers: steps, sleep, heart rate and energy over a day, a week or a
month, and what they say when there is nothing to show.

## Requirements

### Requirement: Detail layout

A Home detail screen SHALL have the date bar (see shared-ui "Date bar") with Day, Week and Month in its dialog, in
sight while the rest scrolls, a big number, a chart and three tiles. It SHALL open on Day with the day Home
shows. The arrow to a later period SHALL be off on the current one. Week and Month SHALL list the days with
data, newest first, and tapping one SHALL open it on Day.

#### Scenario: Opening Steps from Home shows the same number

- **GIVEN** 4,200 steps and 3.0 km today in Health Connect, and a goal of 10,000
- **WHEN** the person taps Home's climb card
- **THEN** Steps opens on Day with "Today", 4,200 steps, 3.0 km and 42% of the goal, as Home shows
- **AND** the arrow to a later day is off
- **AND WHEN** they tap Back, Home shows
- **VERIFY** flow `.maestro/health-details/steps-day.yaml`

#### Scenario: A week's average, total, best day and goal days

- **GIVEN** a goal of 10,000 and last week's steps in Health Connect: Monday 12,400, Tuesday 6,100,
  Thursday 10,000 and Saturday 3,500, and none on the other days
- **WHEN** the person opens Steps, picks Week in the date's dialog and taps the arrow to the earlier week
- **THEN** the number is 8,000 a day, "average of 4 days with data"
- **AND** the tiles read Total 32,000, Best day 12,400 and Goal days "2 of 4"
- **AND** the list has Saturday, Thursday, Tuesday and Monday, with Goal on Monday and Thursday only, and no
  row for the other days
- **AND WHEN** they tap Tuesday, Day shows that Tuesday with 6,100 steps, and Back returns to the week
- **VERIFY** flow `.maestro/health-details/steps-week.yaml`

#### Scenario: A month, and distance in miles

- **GIVEN** distance set to miles, and last month's steps in Health Connect: 8,000 with 6.4 km on the 3rd,
  12,000 with 9.6 km on the 10th
- **WHEN** the person opens Steps, picks Month in the date's dialog and taps the arrow to the earlier month
- **THEN** the number is 10,000 a day over 2 days, and the days read 4.0 mi and 6.0 mi
- **VERIFY** flow `.maestro/health-details/steps-month.yaml`

#### Scenario: Steps two apps counted aren't added twice

- **GIVEN** a phone and a watch that both wrote the same walk of 1,000 steps
- **WHEN** Steps shows that day, its week or its month
- **THEN** it counts 1,000 steps, as Health Connect does
- **VERIFY** manual (Health Connect merges them, and flows have one writing app); `HealthDetailRepositoryTest`
  checks that Peak asks Health Connect for its totals and reads no single records

#### Scenario: The day the clocks change

- **GIVEN** a phone in Zagreb, and steps on 25 October 2026, which has 25 hours, and on 29 March 2026, which
  has 23
- **WHEN** Steps shows those days, and their weeks
- **THEN** Day covers all 25 or 23 hours, and the week has 7 days with those steps on their own day
- **VERIFY** manual (a flow can't change the phone's date); checked by `HealthDetailRepositoryTest`

#### Scenario: Picking a day in the calendar of a detail screen

- **GIVEN** the last week's steps above, and Steps on Week
- **WHEN** the person taps the date and picks a day of that week in the calendar
- **THEN** the week with that day shows, with 8,000 a day
- **VERIFY** flow `.maestro/health-details/steps-week.yaml`

### Requirement: Detail states

A detail screen SHALL say which of these it is, and SHALL NOT show any of them as zero: still loading, no
Health Connect, no permission for this data, a read that failed, a period without data, and a day that isn't
over. A result SHALL only be shown for the period the person has chosen.

#### Scenario: A period without data

- **GIVEN** no steps in Health Connect yesterday
- **WHEN** the person opens Steps and taps the arrow to the earlier day
- **THEN** it says "No data for this day", without a number, a chart or tiles
- **AND** Day, Week, Month and the arrows still work
- **VERIFY** flow `.maestro/health-details/steps-day.yaml`

#### Scenario: Peak can't read steps

- **GIVEN** Health Connect is installed and Peak wasn't allowed to read steps
- **WHEN** Steps opens
- **THEN** it says Peak has no access, with Allow access, which opens Health Connect's permission screen
- **AND** after the person turns it down, the button opens Health Connect's settings instead
- **AND** without Health Connect it offers to get it from Google Play
- **VERIFY** manual (Home shows its connect card instead of the climb then, so a flow can't get there;
  checked by hand with the permission taken away while Steps was open); unit tests `HealthDetailViewModelTest`

#### Scenario: A failed read offers Retry

- **GIVEN** Health Connect fails when Peak reads
- **WHEN** Steps loads
- **THEN** it says Peak couldn't read Health Connect, with Retry, and shows no number
- **AND WHEN** the person taps Retry and the read works, the steps show
- **VERIFY** manual (a flow can't make Health Connect fail); checked by `HealthDetailViewModelTest`

#### Scenario: Switching fast shows only the last choice

- **GIVEN** Steps on Day while Health Connect answers slowly
- **WHEN** the person taps Week and right after it Month, and the week's answer arrives last
- **THEN** Month shows the month's steps, and the week's never show
- **VERIFY** manual (Health Connect answers too fast on the emulator); checked by `HealthDetailViewModelTest`

#### Scenario: Days Peak may not see

- **GIVEN** Peak may read steps but not past data
- **WHEN** the person goes to a period that starts more than 30 days ago
- **THEN** a note says Peak may only see Health Connect's data from 30 days before it was connected, with
  Allow past data
- **AND** with past data allowed, or in a later period, there is no note
- **VERIFY** manual (a flow can't take the permission away; checked by hand after `pm revoke`); unit tests
  `HealthDetailViewModelTest`

### Requirement: Sleep detail

Sleep SHALL show a day's main sleep: the time asleep, bedtime, wake-up and time in bed, and its stages when an
app recorded them. A week or month SHALL show the average time asleep, bedtime and wake-up over the days with a
main sleep, and how many were 7 hours or longer. Home's tile SHALL show the same number: today's main sleep, or
yesterday's when today has none, and then the tile SHALL say "Yesterday" with its times. Time recorded as awake
SHALL NOT count as asleep.

#### Scenario: Last night with its stages

- **GIVEN** sleep from 23:00 to 00:05 today in Health Connect: 20 min deep, 30 min light, 10 min REM and
  5 min awake
- **WHEN** the person taps Home's Sleep tile, which reads "1 h 00 min"
- **THEN** Sleep opens on Today with 1 h 00 min, the four stages with their minutes, bedtime 23:00, woke up
  00:05 and time in bed 1 h 5 min
- **AND** the tile doesn't say Yesterday
- **VERIFY** flow `.maestro/health-details/sleep-day.yaml`

#### Scenario: The tile's sleep opens on its own day

- **GIVEN** 30 minutes of sleep yesterday evening and none that ended today, so Home shows yesterday's
- **WHEN** Home shows
- **THEN** the Sleep tile says Yesterday above 23:00 – 23:30
- **AND WHEN** the person taps it, Sleep opens on Yesterday with the tile's 0 h 30 min
- **AND WHEN** they tap the arrow to the later day, Today says there is no data
- **VERIFY** flow `.maestro/health-details/sleep-yesterday.yaml`

#### Scenario: A week of nights

- **GIVEN** last week's sleep: 7 h 30 that ended on Monday, 6 h on Tuesday and 8 h on Thursday, without stages
- **WHEN** the person opens last week in Sleep
- **THEN** the average is 7 h 10 min over 3 nights, average bedtime 23:00, wake-up 06:10, and 2 of 3 nights
  were 7 hours or longer
- **AND** the list has those three days only; Tuesday opens with 6 h 00 min, no stages, and 6 h 0 min in bed
- **VERIFY** flow `.maestro/health-details/sleep-week.yaml`

#### Scenario: Yesterday's sleep in Croatian with large text

- **GIVEN** the same sleep, Peak in Croatian and Android's largest font size
- **WHEN** Home shows
- **THEN** the Sleep tile shows "Jučer" and both times in full, and TalkBack reads "Jučer" as part of the tile
- **VERIFY** manual (a flow can't change the font size); checked by hand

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

### Requirement: Access per number

Each detail screen SHALL need only its own number's permission.

#### Scenario: Peak can't read this data

- **GIVEN** Peak has no Health Connect permission
- **WHEN** the person taps Home's Sleep tile
- **THEN** Sleep says Peak can't read this yet, without a number, with Allow access
- **AND WHEN** they tap it and choose Don't allow, the button opens Health Connect's settings instead
- **VERIFY** flow `.maestro/shared-ui/empty-state-no-access.yaml`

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
