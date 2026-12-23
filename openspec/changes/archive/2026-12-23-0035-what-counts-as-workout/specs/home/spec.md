## ADDED Requirements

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
