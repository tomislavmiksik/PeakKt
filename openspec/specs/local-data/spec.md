# local-data Specification

## Purpose

What Peak keeps on the phone (profile, block targets, measurements, progress photos and
preferences), and that it survives restarts and app updates instead of being wiped.

## Requirements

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

#### Scenario: Updating from database version 7 keeps the profile and adds the goal answers

- **GIVEN** a database at version 7 with a user "Ana", height 168 cm, birth year 1990, sex
  Female, goal weight 68.0 kg and a Training day type of 4 / 5 / 5 blocks
- **WHEN** the app opens it with database version 8
- **THEN** the name, height, birth year, sex, goal weight and Training day type are unchanged
- **AND** activity level, goal, pace, goal kcal and body fat read as not set
- **AND** On my feet, Lose weight on Standard, 2,180 kcal and 21.8 % can be saved and read back
- **AND** a daily target stored at version 7 keeps its blocks, and its kcal reads as not set
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't
  install an older build mid-flow, so the version 7 database is built from its exported
  schema)

#### Scenario: Updating from database version 8 keeps logs and adds kcal

- **GIVEN** a database at version 8 with a custom food "Skyr" (63 kcal, 11 g protein, 4 g
  carbs, 0.2 g fat per 100 g) and 150 g of it logged today, and a button entry of 25 g
  protein and 15 g carbs
- **WHEN** the app opens it with database version 9
- **THEN** "Skyr" and both entries keep their grams
- **AND** the Skyr entry reads 94.5 kcal (its food's kcal × grams) and the button entry
  184 kcal (4 / 4 / 9 kcal per gram plus the hidden share)
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't
  install an older build mid-flow, so the version 8 database is built from its exported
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

### Requirement: The food catalogue is kept apart from the person's data

The built-in foods SHALL live in their own database file, filled from the bundled list (or a
newer downloaded one) whenever it is missing or older, and SHALL be left out of Android's
backup and device transfer. A food the person logs SHALL be copied into Peak's own database,
so logs and their foods are backed up and keep their names when the catalogue changes.

#### Scenario: The catalogue fills once and comes back when it is missing

- **GIVEN** a fresh install, or a phone restored from a backup without the catalogue file
- **WHEN** Peak starts
- **THEN** the catalogue has every food of the bundled list, "Chicken, breast, boneless,
  skinless, raw" among them, each once
- **AND** starting again doesn't write them a second time, and a newer list version
  updates their values without touching logged entries or custom foods
- **VERIFY** manual (checked by the instrumented test `FoodCatalogSeederTest` and the unit
  test `FoodCatalogSeedPlanTest`)

#### Scenario: The backup leaves out the catalogue

- **GIVEN** Peak's backup rules
- **WHEN** Android makes a cloud backup or a device-to-device transfer
- **THEN** `peak_database` and the preferences are included, and `peak_food_catalog` and the
  downloaded food lists are not
- **VERIFY** manual (checked by reading `backup_rules.xml` and `data_extraction_rules.xml` in
  the report, and by `adb shell bmgr backupnow` in the report's exploration: Maestro can't
  run a backup)

### Requirement: Barcodes the person links are kept with their data

A barcode the person links to a food SHALL be stored in Peak's own database with that food,
backed up with their logs, and removed when the food is deleted. Updating Peak SHALL keep
every log, food and link.

#### Scenario: Updating from database version 9 keeps logs and adds barcode links

- **GIVEN** a database at version 9 with the food "Skyr" and 150 g of it logged today
- **WHEN** the app opens it with database version 10
- **THEN** "Skyr" and its entry keep their grams and kcal, and a barcode can be linked to
  "Skyr" and found again
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't install
  an older build mid-flow)

### Requirement: Answers from before the refinement

Activity levels and paces saved by change 0018 SHALL read as the new ones without a database
migration: "Training 3–5× a week" as Mostly sitting, "Very active" as Physical work, Gentle
as 0.25 kg a week and Standard as 0.5 kg a week. The saved goal kcal and blocks SHALL stay as
they are.

#### Scenario: A profile saved with the old answers reads as the new levels

- **GIVEN** a profile saved with activity "Training 3–5× a week", Lose weight on Standard and
  2,800 kcal
- **WHEN** the updated app reads it
- **THEN** the activity is Mostly sitting, the pace 0.5 kg a week and the goal kcal still
  2,800
- **AND** "Very active" reads as Physical work and Gentle as 0.25 kg a week
- **VERIFY** manual (unit test `EnergyConvertersTest`: flows can't install the older build
  mid-run)
