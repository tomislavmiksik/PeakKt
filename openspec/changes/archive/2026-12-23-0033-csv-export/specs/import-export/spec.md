## MODIFIED Requirements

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

## ADDED Requirements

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
