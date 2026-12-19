# Spec delta: progress

## Purpose

The Progress tab: weigh-ins, body fat and body measurements logged in Peak or read from Health
Connect, shown as a weekly average with its trend and as the latest measurements, and the New
measurement sheet that logs them and saves weight and body fat to Health Connect.

## ADDED Requirements

### Requirement: First day on Progress

While Peak holds no weigh-in and no measurement, the Progress tab SHALL show a full-screen empty
state, "Your progress starts here", with Log first weigh-in, which opens the New measurement
sheet, and Add measurements.

#### Scenario: First day shows the empty state

- **GIVEN** a fresh install that finished onboarding with Health Connect permissions denied, so
  Peak holds no weigh-ins or measurements
- **WHEN** the person taps Progress in the bottom bar
- **THEN** "Your progress starts here" shows with "Log first weigh-in" and "Add measurements"
- **AND WHEN** they tap Log first weigh-in, the New measurement sheet opens with "Today" and an
  empty weight field, and + fills it with "70.0"
- **AND WHEN** they tap Cancel, the empty state is still there
- **VERIFY** flow `.maestro/progress/first-day.yaml`

### Requirement: Weight card

Progress SHALL show the 7-day average weight with the change since the first weigh-in, an
8-week chart of weekly averages with the goal weight as a line, and chips for This week, To goal
(with a goal weight) and Body fat (with a body fat entry). Home's weight card and Profile's
header card SHALL use the same weigh-ins, and Home's weight card SHALL open the Progress tab.

#### Scenario: Logging a first weigh-in fills Progress, Home and Profile

- **GIVEN** the first day on Progress, Health Connect permissions denied, a goal weight of
  90.0 kg saved in Profile and weight in kg
- **WHEN** the person taps Log first weigh-in, types weight "94.2" and body fat "21.8", and taps
  Save
- **THEN** the sheet closes, "Measurement saved" shows, and the weight card reads "94.2 kg",
  with the chips To goal "4.2 kg" and Body fat "21.8 %"
- **AND** Home's weight card reads "94.2 kg", and tapping it opens the Progress tab
- **AND** Profile's header card reads "94.2 kg · goal 90.0 kg" after the height
- **AND** after the app restarts, Progress still reads "94.2 kg"
- **VERIFY** flow `.maestro/progress/log-weight.yaml`

### Requirement: Measurements card

Progress SHALL show waist, chest, arms and thighs, each with its latest value and the change since
the one before, and the date of the latest entry; without any, it SHALL show "No measurements
yet" with Add measurements.

#### Scenario: Logging measurements, and Undo

- **GIVEN** Progress with one weigh-in and no measurements, Health Connect permissions denied,
  lengths in cm
- **WHEN** the person taps New measurement, types waist "98.5" and chest "108", and taps Save
- **THEN** the measurements card reads Waist "98.5 cm" and Chest "108.0 cm", Arms and Thighs
  "–", and "last" with today's date
- **AND WHEN** they tap Undo on "Measurement saved", the card is back to "No measurements yet"
- **VERIFY** flow `.maestro/progress/log-measurements.yaml`

### Requirement: New measurement sheet

The sheet SHALL take today's weight with a − / + stepper or typing, an optional body fat, and
optional waist, chest, arm and thigh, in the person's units, and store them in metric. Values out
of range SHALL show an inline error and keep Save disabled; Cancel SHALL store nothing.

#### Scenario: Weight in pounds and lengths in inches

- **GIVEN** the first day on Progress, Health Connect permissions denied, weight in lb and
  height in ft and in
- **WHEN** the person opens New measurement, types weight "207.5" and waist "38.5", and taps
  Save
- **THEN** the weight card reads "207.5 lb", Waist reads "38.5 in", and Home's weight card
  "207.5 lb"
- **AND** after switching weight to kg and height to cm in Profile's Units dialog, Progress
  reads "94.1 kg" and Waist "97.8 cm"
- **VERIFY** flow `.maestro/progress/units.yaml`

#### Scenario: Invalid values keep Save disabled

- **GIVEN** the New measurement sheet with weight in kg and lengths in cm
- **WHEN** the person types weight "12"
- **THEN** "Enter 30–300 kg" shows under weight, in the error colour, and Save is disabled
- **AND** with weight "94.2" and body fat "80", "Enter 3–60 %" shows under body fat and Save
  stays disabled
- **AND** with body fat cleared, both errors are gone and Save is enabled
- **VERIFY** flow `.maestro/progress/invalid.yaml`

### Requirement: Weight and body fat sync with Health Connect

While Peak may write to Health Connect, it SHALL save weight and body fat there too (one record
per day), including entries saved before; it SHALL read them from every app, all history on the
first sync, when Progress, Home or Profile opens, on pull to refresh and hourly in the
background, without counting its own twice. The latest per day wins; Health Connect wins ties.

#### Scenario: A weigh-in saved to Health Connect comes back after Peak's data is cleared

- **GIVEN** Peak with Health Connect permissions granted and weight in kg
- **WHEN** the person logs weight "93.7" on Progress, then Peak's data is cleared and they go
  through onboarding again (Health Connect permissions still granted)
- **THEN** Progress shows the weight card labelled "Health Connect", not the first-day state
- **AND** Profile's header card reads "93.7 kg", and New measurement shows "last 93.7 kg" under
  weight
- **AND** logging "93.9" today and clearing Peak's data again gives "93.9 kg" there: the day's
  record was replaced, not added
- **VERIFY** flow `.maestro/progress/health-connect-sync.yaml`

#### Scenario: Entries saved before connecting go to Health Connect once connected

- **GIVEN** Peak with Health Connect permissions denied, and weight "93.5" logged today, so it is
  in Peak only
- **WHEN** the person connects Health Connect from Profile and allows all
- **THEN** after Peak's data is cleared and onboarding is done again, Profile's header card
  reads "93.5 kg": the entry reached Health Connect
- **VERIFY** flow `.maestro/progress/health-connect-connect-later.yaml`

#### Scenario: A weigh-in from another app shows on Progress and Home

- **GIVEN** Peak connected to Health Connect, and a scale app that wrote 88.4 kg today and
  88.8 kg six days ago to Health Connect, with no weigh-ins in Peak
- **WHEN** the person opens Progress, or pulls to refresh it
- **THEN** the weight card reads "88.6 kg" labelled "Health Connect", and Home's weight card
  reads "88.6 kg"
- **AND** after the scale app deletes today's record, the next refresh reads "88.8 kg"
- **AND** with Peak closed, a new weigh-in from the scale app reaches Peak within the hourly
  background sync, so Home shows it on opening without a refresh
- **VERIFY** manual (flows can't write another app's Health Connect records or wait for
  WorkManager; covered by `MeasurementRepositoryImplTest` and `WeightTrendTest` with a fake
  Health Connect, and by hand on the emulator)

#### Scenario: Without write access, the entry stays in Peak with a note

- **GIVEN** Peak with Health Connect read permissions granted but weight and body fat write
  refused
- **WHEN** the person logs weight "94.2" and taps Save
- **THEN** the weight card reads "94.2 kg", and the snackbar reads "Saved in Peak. Health
  Connect didn't accept it." in the neutral style, not the error colour
- **VERIFY** flow `.maestro/progress/health-connect-write-refused.yaml`
