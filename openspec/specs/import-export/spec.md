# import-export Specification

## Purpose

TBD - created by archiving change 0027-hevy-import. Update Purpose after archive.

## Requirements

### Requirement: Import and export screen

The Import and export row in Profile's Your data card SHALL open "Import and export", with an
Import card holding a From Hevy row and a From a Peak export row, each opening Android's file
picker, and a note that imported days show on Progress; then an Export card. Back SHALL return to
Profile and settings.

#### Scenario: Import and export opens from Profile, and Back returns

- **GIVEN** a fresh install that finished onboarding, on Home
- **WHEN** the person opens Profile, taps Import and export, then Back, then Back again
- **THEN** "Import and export" shows the Import card with "Bring your history into Peak from a
  CSV file.", the From Hevy row reading "Weight, body fat and measurements" and the From a Peak
  export row reading "A file you exported from Peak, on this phone or another"
- **AND** the Export card reads "Save your data as CSV files to keep, or to open in a
  spreadsheet."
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

### Requirement: Export card

The Export card SHALL offer a Measurements and a Food log tile with their days, ticked at first
when something is logged, else "Nothing logged yet". The button SHALL count the ticked files and be
disabled with none. Export SHALL write one CSV file per ticked kind, open Android's share menu with
them, and then show "last <date>". A "What's in the files" card SHALL list the files' columns.

#### Scenario: Exporting both shares two files, and the card reads last today

- **GIVEN** a fresh install that finished onboarding (About you's weigh-in today) with 222 g of
  "Chicken, breast, boneless, skinless, raw" logged today on Nutrition
- **WHEN** the person opens Import and export
- **THEN** the Export card shows no "last" date, Measurements reads "Weight, body fat, waist,
  chest, hips, arms, thighs · 1 day" and Food log "Everything you logged, with grams and macros ·
  1 day", both ticked, and the button reads "Export 2 files"
- **AND** What's in the files lists `peak-measurements-<today>.csv` and `peak-food-log-<today>.csv`
  with their columns
- **AND WHEN** they tap Export 2 files, Android's share menu opens with the two files
- **AND WHEN** they go back from the share menu, the Export card reads "last <today>"
- **AND** the files hold `date,weight_kg,body_fat_percent,waist_cm,chest_cm,hips_cm,arms_cm,thighs_cm`
  with one row per day, and `date,time,food,grams,kcal,protein_g,carbs_g,fat_g` with one row per
  entry, quick adds with food and grams empty
- **VERIFY** flow `.maestro/import-export/export-both.yaml` (the share menu opens); unit tests
  `PeakCsvWriterTest` and `PeakExportReaderTest` for what the files hold and the round trip (the
  share menu is Android's own screen)

#### Scenario: Unticking one leaves Export 1 file, unticking both disables Export

- **GIVEN** the same start as "Exporting both shares two files, and the card reads last today"
- **WHEN** the person opens Import and export and taps the Food log tile
- **THEN** Food log is unticked and the button reads "Export 1 file"
- **AND WHEN** they also tap the Measurements tile, the button reads "Export" and is disabled
- **AND WHEN** they tap Food log again, the button reads "Export 1 file" and is enabled
- **VERIFY** flow `.maestro/import-export/export-untick.yaml`

#### Scenario: Nothing logged disables Export

- **GIVEN** Peak with no measurement and no food log entry
- **WHEN** the person opens Import and export
- **THEN** both tiles read "Nothing logged yet" and can't be ticked, the button reads "Export"
  and is disabled, and there is no What's in the files card
- **VERIFY** unit test `ExportViewModelTest` and the previews; no flow, because onboarding always
  saves About you's weigh-in, so a fresh install has a measurement day

### Requirement: Import a Peak measurements file

From a Peak export SHALL read a Peak measurements file (recognised by its header, any column order)
into the same preview, Days Peak already has, Health Connect switch and Done as a Hevy file, titled
"Import a Peak export", without the Arms and thighs card and without Hevy's note on what Peak
doesn't keep. Values SHALL be read as kg, % and cm whatever Peak's units.

#### Scenario: A Peak measurements file comes back in lb

- **GIVEN** a fresh install that finished onboarding (94.1 kg today), with Health Connect
  permissions denied and `peak-measurements.csv` in Download (from `push-fixtures.sh`: 5 days
  ending today, 91.0 kg on the 4 earlier days and 90.0 kg today, body fat 18.0 % two days ago,
  waist 84.0 cm today)
- **WHEN** the person taps From a Peak export and picks `peak-measurements.csv`
- **THEN** "Import a Peak export" shows "5 days · <4 days ago> – <today>", Weight "5 weigh-ins",
  Body fat "1 day" and Waist "1 day", no Arms and thighs card, and Days Peak already has "1 day"
- **AND WHEN** they tap Overwrite with the file's and "Import 5 days", Done reads "5 days
  imported"
- **AND WHEN** they set Units to lb, Progress's last weigh-in reads 198.4 lb, today
- **VERIFY** flow `.maestro/import-export/peak-measurements-lb.yaml`

### Requirement: Import a Peak food log

From a Peak export SHALL read a Peak food log into a preview with Foods and Quick adds counts,
Days Peak already has (days with any entry) and "Import N days". A row SHALL link to the food with
exactly its name, else be added to the day's quick add, with the row's kcal and macros. Keep Peak's
SHALL skip days Peak has; Overwrite SHALL replace their entries. Done SHALL offer See it on
Nutrition.

#### Scenario: A Peak food log comes back on Nutrition

- **GIVEN** a fresh install that finished onboarding, with nothing logged on Nutrition, and
  `peak-food-log.csv` in Download (yesterday: 200 g of "Chicken, breast, boneless, skinless, raw"
  and a made-up "Soup, homemade, with beans" that isn't a Peak food; today: 250 g of the chicken
  at 300 kcal and a quick add of 450 kcal)
- **WHEN** the person taps From a Peak export and picks `peak-food-log.csv`
- **THEN** the preview reads "2 days · <yesterday> – <today>", Foods "3 entries" and Quick adds
  "1 entry", with no Days Peak already has card, and the button reads "Import 2 days"
- **AND WHEN** they tap it, Done reads "2 days imported"
- **AND WHEN** they set Tracking to Calories and macros and open Nutrition, today reads 750 kcal
  eaten (300 + 450), with the chicken's 250 g in Logged today and the quick add as "Added with
  buttons"
- **VERIFY** flow `.maestro/import-export/peak-food-log.yaml`

#### Scenario: Overwrite replaces a day's food log

- **GIVEN** a fresh install that finished onboarding, with one protein block (+1) logged today on
  Nutrition, and `peak-food-log.csv` in Download
- **WHEN** the person picks `peak-food-log.csv` from a Peak export
- **THEN** Days Peak already has reads "1 day" with Keep Peak's selected, and the button reads
  "Import 1 day"
- **AND WHEN** they tap Overwrite with the file's and "Import 2 days", then set Tracking to
  Calories and macros, Nutrition today reads 750 kcal eaten: the protein block is gone
- **VERIFY** flow `.maestro/import-export/peak-food-log-overwrite.yaml`

### Requirement: Files that aren't Peak's

From a Peak export SHALL show "Peak can't read this file", saying it needs a file exported from
Peak, with Choose another file, for any file that isn't a Peak measurements file or food log, and
SHALL import nothing.

#### Scenario: A Hevy file picked from a Peak export imports nothing

- **GIVEN** a fresh install that finished onboarding, with `hevy-measurements.csv` in Download
- **WHEN** the person taps From a Peak export and picks `hevy-measurements.csv`
- **THEN** "Import a Peak export" shows "Peak can't read this file" and "Peak needs a file
  exported from Peak: peak-measurements-….csv or peak-food-log-….csv. Nothing was imported."
- **AND** Choose another file opens the file picker again
- **VERIFY** flow `.maestro/import-export/peak-wrong-file.yaml`

### Requirement: Home after See it on Progress

See it on Progress SHALL leave the import when it opens Progress, so that Home in the bottom bar
opens Home afterwards, not the import's Done screen.

#### Scenario: Home opens Home after See it on Progress

- **GIVEN** a fresh install with Health Connect permissions denied and 94.1 kg today, that
  imported 9 days from `hevy-measurements.csv` and is on Done
- **WHEN** the person taps See it on Progress and then Home in the bottom bar
- **THEN** Progress shows the 7-day average of 91.4 kg, and then Home shows, with its tab
  selected and no Done screen
- **AND** Progress in the bottom bar opens Progress again, with 91.4 kg
- **VERIFY** flow `.maestro/import-export/hevy-progress-then-home.yaml`
