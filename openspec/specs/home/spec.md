# home Specification

## Purpose

TBD - created by archiving change 0028-home-soft-tints. Update Purpose after archive.

## Requirements

### Requirement: Today tile badges

Each Today tile on Home SHALL show its icon in a circle badge filled with its data family's soft
tint, the icon in that family's text colour: Sleep the sleep family, Heart rate the heart family,
Burned and Active the activity family. No tile SHALL use the error colours.

#### Scenario: Today tiles show soft circle badges

- **GIVEN** Home with today's data: 7 h 12 min of sleep, a heart rate of 58 bpm, 2,140 kcal
  burned and 54 active minutes (the tiles' preview data)
- **WHEN** Home is shown in light theme and in dark theme
- **THEN** Sleep's icon sits in a circle in the sleep tint, Heart rate's in a circle in the
  rose heart tint, and Burned's and Active's in circles in the activity tint, each icon in its
  family's text colour
- **AND** in dark theme each badge is a faint tint, not a solid block, and nothing on the tiles
  uses the error red
- **VERIFY** manual (Maestro can't read colours; checked on the light and dark preview renders
  in `.agents/runs/0028-home-soft-tints/` and on the device); text contrast on every tint by
  `DataColorsTest`

#### Scenario: Today tiles without data keep their badges

- **GIVEN** Home with no data for today (no sleep, no heart rate, no calories, no workouts)
- **WHEN** Home is shown
- **THEN** each tile still shows its tinted circle badge with "—" and its empty line, as in the
  scenario above
- **VERIFY** manual (checked on the no-data preview render in light and dark)

### Requirement: Weight and activity badges

Home's Weight card SHALL show its icon in a circle in the weight family's soft tint, and each
Recent activity row SHALL show its category icon in a circle: the activity family's soft tint for
strength, walking, running and cycling, the heart family's for cardio, and a neutral surface for
Other.

#### Scenario: Weight card badge is a weight tinted circle

- **GIVEN** a weekly average weight of 94.1 kg, 0.7 % down, and also no weigh-ins this week
- **WHEN** Home is shown in light theme and in dark theme
- **THEN** the Weight card's scale icon sits in a circle (not a rounded square) in the weight
  tint, a faint tint in dark theme, with or without a weight
- **VERIFY** manual (checked on the Weight card's preview renders in light and dark, and on the
  device)

#### Scenario: Recent activity badges follow the category

- **GIVEN** recent sessions of each category: strength "Push A", cardio, walking, running,
  cycling and other
- **WHEN** Home's Recent activity card is shown in light theme and in dark theme
- **THEN** each row's icon sits in a circle; strength, walking, running and cycling in the
  activity tint, cardio in the rose heart tint, other in the neutral surface with a grey icon
- **VERIFY** unit test `ActivityTintTest` (each category's tint); manual for the circles and the
  look in light and dark (preview renders)

### Requirement: Climb chip and week bars use the activity tint

Home's Climb card SHALL show the percentage of the step goal in a pill filled with the activity
family's soft tint. The Week chart SHALL draw days under the step goal in the activity soft tint,
days that reached it in the activity colour, and future and empty days in a neutral surface.

#### Scenario: Climb chip is an activity tinted pill

- **GIVEN** 6,240 steps today with a goal of 10,000
- **WHEN** Home is shown in light theme and in dark theme
- **THEN** "62%" sits in a fully rounded pill in the activity tint with the activity text colour,
  a faint tint in dark theme
- **VERIFY** manual (checked on the Climb card's preview renders in light and dark, and on the
  device)

#### Scenario: Week bars under the goal are soft, reached days full

- **GIVEN** a week with a goal of 10,000 steps: Monday 12,400, Tuesday 6,100, Wednesday 0, and
  today Thursday 4,200, Friday to Sunday still to come
- **WHEN** Home's Week chart is shown in light theme and in dark theme
- **THEN** Monday's bar is the full activity colour; Tuesday's and today's bars are the activity
  soft tint, a faint tint in dark theme instead of a solid green; Wednesday and Friday to Sunday
  are short neutral stubs
- **VERIFY** unit test `ActivityTintTest` (each day's bar colour); manual for the look in light
  and dark (preview renders)

### Requirement: What counts as a workout

Peak SHALL count an exercise session from Health Connect as a workout when the person logged it
(actively recorded or entered by hand), whatever its length, or when it lasted at least 20 minutes.
A shorter session that was recorded automatically, or whose app didn't say how it was recorded,
SHALL NOT count. Home's Active tile and Recent activity SHALL show workouts only. Steps, distance
and calories SHALL still include every session's.

#### Scenario: A short detected walk isn't a workout

- **GIVEN** today a watch detected a walk of 8 minutes by itself, and the person recorded a
  strength session "Push A" of 54 minutes
- **WHEN** Home is shown
- **THEN** the Active tile shows 54 min and "1 workout today"
- **AND** Recent activity lists "Push A" and not the walk
- **VERIFY** manual (no flow can put exercise sessions into Health Connect yet; Peak doesn't get a
  write permission for it); unit tests `WorkoutRuleTest`, `HealthConnectWorkoutsTest` and
  `HomeWorkoutsTest`

#### Scenario: A detected walk counts from 20 minutes

- **GIVEN** today a watch detected three walks by itself: 19 min 59 s, 20 min and 42 min
- **WHEN** Home is shown
- **THEN** the Active tile shows 62 min and "2 workouts today"
- **AND** Recent activity lists the walks of 20 and 42 minutes only
- **VERIFY** manual (as above); unit tests `WorkoutRuleTest` and `HealthConnectWorkoutsTest`

#### Scenario: A session the person logged counts whatever its length

- **GIVEN** today the person recorded a run of 6 minutes, and typed in a strength session of 10
  minutes
- **WHEN** Home is shown
- **THEN** the Active tile shows 16 min and "2 workouts today", and Recent activity lists both
- **VERIFY** manual (as above); unit tests `WorkoutRuleTest` and `HealthConnectWorkoutsTest`

#### Scenario: A session without a recording method counts from 20 minutes

- **GIVEN** today an app that doesn't say how it recorded them saved sessions of 15 and 30 minutes
- **WHEN** Home is shown
- **THEN** the Active tile shows 30 min and "1 workout today", and Recent activity lists the
  30-minute one only
- **VERIFY** manual (as above); unit tests `WorkoutRuleTest` and `HealthConnectWorkoutsTest`

#### Scenario: Only short detected walks looks like a day without workouts

- **GIVEN** Health Connect is connected, and the last 7 days hold only detected walks of 5 to 12
  minutes, with 6,840 steps and 4.9 km today
- **WHEN** Home is shown
- **THEN** the Active tile shows 0 min and "No workouts today", and Recent activity its text for
  no workouts in the last 7 days
- **AND** the climb card still shows 6,840 steps and 4.9 km, with no error and no prompt to
  connect Health Connect
- **VERIFY** manual (as above); unit tests `HealthConnectWorkoutsTest` and `HomeWorkoutsTest`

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
