## ADDED Requirements

### Requirement: Times on Home follow the phone's clock

Home SHALL write the times of the sleep it shows and of recent workouts in the phone's 12-hour or 24-hour format, as
the Sleep screen does.

#### Scenario: The Sleep tile and the Sleep screen write the same times

- **GIVEN** 30 minutes of sleep yesterday from 23:00 to 23:30, so Home shows yesterday's
- **WHEN** the person taps the Sleep tile
- **THEN** bedtime and wake-up time on the Sleep screen are written as on the tile
- **VERIFY** flow `.maestro/health-details/sleep-yesterday.yaml`

#### Scenario: Both formats

- **GIVEN** that sleep, and the phone set to the 24-hour format
- **WHEN** Home shows
- **THEN** the tile reads "23:00 – 23:30"
- **AND** with the 12-hour format it reads "11:00 PM – 11:30 PM"
- **VERIFY** manual (a flow can't change the phone's clock setting)
