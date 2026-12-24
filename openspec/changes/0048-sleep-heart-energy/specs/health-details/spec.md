## ADDED Requirements

### Requirement: Sleep detail

Sleep SHALL show the last sleep that ended on a day: its length from start to end, bedtime and wake-up time,
and, only when an app recorded stages, how long each took and the time asleep. A week or month SHALL show the
average length, bedtime and wake-up over the nights with data, and how many were 7 hours or longer.

#### Scenario: Last night with its stages

- **GIVEN** sleep from 23:00 to 00:05 today in Health Connect: 20 min deep, 30 min light, 10 min REM and
  5 min awake
- **WHEN** the person taps Home's Sleep tile, which reads "1 h 05 min"
- **THEN** Sleep opens on Today with 1 h 05 min, the four stages with their minutes, bedtime 23:00, woke up
  00:05 and asleep 1 h 0 min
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
- **AND** the list has those three days only; Tuesday opens with 6 h 00 min, no stages, and no time asleep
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

### Requirement: Energy detail

Energy SHALL show the calories burned in a day, split into at rest and active when both are known. A week or
month SHALL show the average over the days for which an app recorded energy. Health Connect's own estimate for
a day without records SHALL only show for today, and SHALL be named as an estimate.

#### Scenario: A week of energy, and a day split into at rest and active

- **GIVEN** last week's energy: 2,140 kcal with 620 active on Monday, 2,400 with 500 active on Wednesday
- **WHEN** the person opens last week in Energy from Home's Burned tile
- **THEN** the average is 2,270 kcal a day over 2 days, with 560 active a day, the highest day 2,400 and
  4,540 in total, and the other days aren't in the list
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
