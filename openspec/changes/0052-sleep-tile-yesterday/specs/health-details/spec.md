# health-details

## MODIFIED Requirements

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
