# Spec delta: local-data

## MODIFIED Requirements

### Requirement: App updates keep stored data

An app update that changes the database SHALL migrate the stored data to the new version
and SHALL NOT wipe it. Every database version from 3 onward SHALL have a migration to the
next one.

#### Scenario: Updating from database version 3 keeps the profile and weight

- **GIVEN** a database at version 3 with a user "Ana" and one weight of 82.5 kg
- **WHEN** the app opens it with the current database version (5)
- **THEN** the user "Ana" and the weight 82.5 kg are still there
- **AND** block sizes and day types can be saved and read back
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't
  install an older build mid-flow, so the version 3 database is built from its exported
  schema)

#### Scenario: Updating from database version 4 keeps the regimen

- **GIVEN** a database at version 4 with a user "Ana", block sizes 25 / 30 / 10 g and a
  Training day type of 7 / 5 / 2 blocks
- **WHEN** the app opens it with database version 5
- **THEN** the user, block sizes and Training day type are unchanged
- **AND** a food, a logged entry, a saved meal, a weekday schedule and a daily target can be
  saved and read back
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't
  install an older build mid-flow, so the version 4 database is built from its exported
  schema)

#### Scenario: Updating from database version 6 keeps the profile and adds the goals

- **GIVEN** a database at version 6 with a user "Ana", height 168 cm, a step goal of 12,000
  and weight in lb (Decision 2)
- **WHEN** the app opens it with database version 7
- **THEN** the name, height, step goal and weight unit are unchanged
- **AND** the goal weight reads as not set and the weekly cardio goal as 120 minutes
- **AND** a goal weight of 68.04 kg and a cardio goal of 150 minutes can be saved and read back
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't
  install an older build mid-flow, so the version 6 database is built from its exported
  schema)

#### Scenario: Updating from database version 7 keeps logs and adds the built-in foods

- **GIVEN** a database at version 7 with a custom food "Skyr" and 150 g of it logged today
- **WHEN** the app opens it with database version 8 and Add food is opened
- **THEN** "Skyr" and its 150 g entry are unchanged
- **AND** the built-in foods are there, "Chicken breast, raw" among them, each once
- **AND** opening Add food again doesn't add them a second time
- **VERIFY** manual (checked by the instrumented tests `MigrationTest` and
  `BuiltInFoodSeederTest`: Maestro can't install an older build mid-flow)
