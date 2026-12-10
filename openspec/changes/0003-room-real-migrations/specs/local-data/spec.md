# Spec delta: local-data

## Purpose

What Peak keeps on the phone (profile, block targets, measurements, progress photos and
preferences), and that it survives restarts and app updates instead of being wiped.

## ADDED Requirements

### Requirement: Stored data survives restarts

Everything Peak stores on the phone SHALL still be there after the app is closed and
started again.

#### Scenario: After onboarding, a restart opens Home, not Welcome

- **GIVEN** a fresh install where the person finished onboarding with the default block
  targets
- **WHEN** the app is stopped and started again without clearing its data
- **THEN** Home shows "Today's climb", and Welcome does not show
- **VERIFY** flow `.maestro/local-data/restart-keeps-data.yaml`

### Requirement: App updates keep stored data

An app update that changes the database SHALL migrate the stored data to the new version
and SHALL NOT wipe it. Every database version from 3 onward SHALL have a migration to the
next one.

#### Scenario: Updating from database version 3 keeps the profile and weight

- **GIVEN** a database at version 3 with a user "Ana" and one weight of 82.5 kg
- **WHEN** the app opens it with the current database version (4)
- **THEN** the user "Ana" and the weight 82.5 kg are still there
- **AND** block sizes and day types can be saved and read back
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't
  install an older build mid-flow, so the version 3 database is built from its exported
  schema)

### Requirement: Files named after Peak

The database SHALL be stored as `peak_database` and the preferences as
`peak_preferences`. An install that only has the old `phoenix_` files SHALL start at
onboarding.

#### Scenario: Updating an install that used the old file names starts at onboarding

- **GIVEN** a build from before this change, installed and onboarded
- **WHEN** it is updated to this change's build and started
- **THEN** Welcome shows "A small climb every day"
- **AND** after onboarding again, a restart opens Home
- **VERIFY** manual (needs the previous build installed first; Maestro can't update an
  installed app)
