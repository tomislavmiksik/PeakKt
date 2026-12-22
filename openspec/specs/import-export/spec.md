# import-export Specification

## Purpose

TBD - created by archiving change 0027-hevy-import. Update Purpose after archive.

## Requirements

### Requirement: Import and export screen

The Import and export row in Profile's Your data card SHALL open "Import and export", with an
Import card ("Bring your history into Peak from a CSV file."), a From Hevy row ("Weight, body
fat and measurements") that opens Android's file picker, and a note that imported days show on
Progress. Back SHALL return to Profile and settings.

#### Scenario: Import and export opens from Profile, and Back returns

- **GIVEN** a fresh install that finished onboarding, on Home
- **WHEN** the person opens Profile, taps Import and export, then Back, then Back again
- **THEN** "Import and export" shows the Import card with "Bring your history into Peak from a
  CSV file." and the From Hevy row reading "Weight, body fat and measurements"
- **AND** the first Back returns to "Profile and settings", and the second to Home
- **VERIFY** flow `.maestro/import-export/open-from-profile.yaml`

### Requirement: Preview of a Hevy file

After a Hevy measurements export is picked, "Import from Hevy" SHALL show, before saving
anything, the file's name, days and first and last day, a pill and count for each kind with
values, Arms and thighs choices when the file has bicep or thigh values, the days Peak already
has with Keep Peak's or Overwrite with Hevy's, the Health Connect switch when Peak may write
there, and "Import N days".

#### Scenario: The preview counts what's in the file

- **GIVEN** a fresh install that finished onboarding (About you's weigh-in, 94.1 kg today), with
  Health Connect permissions denied, and `hevy-measurements.csv` in Download (from
  `push-fixtures.sh`: 10 days ending today, 91.0 kg on each earlier day and 90.0 kg today, body
  fat on 3 days, no circumferences, and one row whose date can't be read)
- **WHEN** the person taps From Hevy on Import and export and picks `hevy-measurements.csv`
- **THEN** the file card reads "hevy-measurements.csv" and "10 days · <the day 9 days ago> –
  <today>"
- **AND** In this file shows Weight "10 weigh-ins", Body fat "3 days" and a muted Measurements
  "none", with the note that neck, shoulders, hips, forearms and calves aren't in Peak, and "1 row
  couldn't be read and is left out."
- **AND** Days Peak already has reads "1 day" (today's weigh-in) with Keep Peak's selected, there
  is no Arms and thighs card and no Health Connect switch, and the button reads "Import 9 days"
- **AND WHEN** the person goes Back, Progress's 7-day average still reads 94.1 kg: nothing was
  saved
- **VERIFY** flow `.maestro/import-export/hevy-preview.yaml`

### Requirement: Files Peak can't read

A file that isn't a Hevy measurements export, or has no value Peak keeps, SHALL show "Peak
can't read this file" with why and Choose another file, and SHALL import nothing.

#### Scenario: A wrong file imports nothing

- **GIVEN** a fresh install that finished onboarding, with `hevy-workouts.csv` (a made-up Hevy
  workout export) in Download
- **WHEN** the person taps From Hevy and picks `hevy-workouts.csv`
- **THEN** "Import from Hevy" shows "Peak can't read this file" and "This looks like Hevy's
  workout export. Peak needs the measurements export, measurement_data.csv. Nothing was
  imported."
- **AND** Choose another file opens the file picker again
- **AND** after the person cancels the picker and goes to Progress, the 7-day average still
  reads About you's 94.1 kg
- **VERIFY** flow `.maestro/import-export/hevy-wrong-file.yaml`

### Requirement: Importing and the Done summary

Import SHALL save the previewed values in one step and then show "N days imported" with the
first and last day, each kind with its count, the days skipped because Peak had them, See it on
Progress (Progress on the All range) and Done (back to Import and export). Imported values SHALL
show on Progress like any entry.

#### Scenario: Imported weigh-ins show on Progress

- **GIVEN** a fresh install that finished onboarding (94.1 kg today), with Health Connect
  permissions denied and `hevy-measurements.csv` in Download (91.0 kg on the 9 earlier days,
  body fat on 3 of them, the latest 17.5 % yesterday)
- **WHEN** the person picks it on Import from Hevy and taps "Import 9 days"
- **THEN** Done shows "9 days imported" with "<the day 9 days ago> – <yesterday>", Weight "9
  weigh-ins", Body fat "3 days" and Skipped "1 day Peak had"
- **AND WHEN** they tap See it on Progress, Progress opens with All selected, the 7-day average
  reads 91.4 kg (six imported days of 91.0 kg and today's 94.1 kg) and body fat 17.5 %
- **VERIFY** flow `.maestro/import-export/hevy-import-progress.yaml`

### Requirement: Days Peak already has

For each day and kind that both the file and Peak have, Keep Peak's (selected at first) SHALL
leave Peak's value, and Overwrite with Hevy's SHALL make Hevy's value the one Progress shows.

#### Scenario: Keep Peak's leaves a day Peak already has

- **GIVEN** a fresh install that finished onboarding, with Health Connect permissions denied, a
  weigh-in of 92.0 kg typed in on Progress today, and `hevy-measurements.csv` in Download (90.0
  kg today, no body fat today)
- **WHEN** the person picks the file on Import from Hevy
- **THEN** Days Peak already has reads "1 day" with Keep Peak's selected, and the button reads
  "Import 9 days"
- **AND WHEN** they tap it, Done shows "9 days imported" and "1 day Peak had" as skipped
- **AND WHEN** they tap Done, "Import and export" shows again
- **AND** Progress's last weigh-in still reads 92.0 kg, today
- **VERIFY** flow `.maestro/import-export/hevy-keep-peak.yaml`

#### Scenario: Overwrite with Hevy's replaces it

- **GIVEN** the same start as "Keep Peak's leaves a day Peak already has" (92.0 kg typed in
  today)
- **WHEN** the person picks the file, taps Overwrite with Hevy's and then "Import 10 days"
- **THEN** Done shows "10 days imported" and nothing skipped
- **AND** Progress's last weigh-in reads 90.0 kg, today
- **VERIFY** flow `.maestro/import-export/hevy-overwrite.yaml`

### Requirement: Arms and thighs

When the file has bicep or thigh values, the preview SHALL let the person pick Left, Right or
Average for arms and for thighs (Average selected at first), and SHALL save that value as
Peak's Arms and Thighs.

#### Scenario: Left, Right or Average for arms and thighs

- **GIVEN** a fresh install that finished onboarding, with Health Connect permissions denied,
  and `hevy-arms-thighs.csv` in Download (one row today: left bicep 36 cm, right bicep 38 cm,
  left thigh 60 cm, right thigh 62 cm)
- **WHEN** the person picks it on Import from Hevy
- **THEN** In this file shows Arms "1 day" and Thighs "1 day", and the Arms and thighs card has
  Average selected for both
- **AND WHEN** they pick Left for Arms, keep Average for Thighs and tap "Import 1 day", Progress's
  measurements card shows Arms 36.0 cm and Thighs 61.0 cm
- **VERIFY** flow `.maestro/import-export/hevy-arms-thighs.yaml`

### Requirement: Also save to Health Connect

When Peak may write weight or body fat to Health Connect, the preview SHALL show "Also save to
Health Connect", on at first; with it on, imported weigh-ins and body fat SHALL also be written
to Health Connect as Peak's records, and Done SHALL say so.

#### Scenario: Also save to Health Connect writes the weigh-ins there

- **GIVEN** a fresh install that finished onboarding (94.1 kg today), with Health Connect
  permissions granted and `hevy-measurements.csv` in Download (10 weigh-ins, body fat on 3 days)
- **WHEN** the person picks the file and, with Also save to Health Connect left on, taps
  "Import 9 days"
- **THEN** Done shows "Also saved to Health Connect."
- **AND** Health Connect's data screen lists Peak's weight on those 9 days and body fat on
  those 3 days (manual check)
- **VERIFY** flow `.maestro/import-export/hevy-health-connect.yaml` (needs emulator-5554's
  Health Connect working again); manual for Health Connect's data screen (outside Peak)
