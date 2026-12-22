# regimen Specification

## Purpose

My regimen: where the person sets their block sizes, their day types and each type's block
targets, the weekly schedule of day types, and the last meal time, all kept on the device.

## Requirements

### Requirement: My regimen shows the saved regimen

My regimen SHALL show the block sizes, a card for each day type with its blocks and kcal, the
weekly schedule and the last meal time. When none is saved, the schedule SHALL show the plan
the app uses (Training on Monday, Wednesday, Friday and Sunday).

#### Scenario: Opening My regimen after onboarding shows its values

- **GIVEN** onboarding finished with Training 4 / 5 / 5 blocks and Rest 4 / 4 / 4 at 25 / 30 / 10 g
  per block (helper `.maestro/_peak/start-on-nutrition.yaml`)
- **WHEN** the user taps the day chip on Nutrition today, then "Edit my regimen"
- **THEN** Block size shows Protein 25 g, Carbs 30 g and Fat 10 g
- **AND** the Training day card shows "4 P", "5 C", "5 F" and "~1670 kcal", and Rest day "4 P",
  "4 C", "4 F" and "~1430 kcal"
- **AND** the schedule shows Mon T, Tue R, Wed T, Thu R, Fri T, Sat R and Sun T
- **AND** Last meal by shows "Not set"
- **VERIFY** flow `.maestro/regimen/overview.yaml`

### Requirement: Block size

Each block size SHALL accept 1 to 100 g and SHALL be saved when the person leaves the field (the
keyboard's Done, another field, or Back) with a valid value. A value on the way to another, such
as the "2" of "25", SHALL NOT be saved.
The new sizes SHALL apply from today and SHALL NOT change past days or logged grams.

#### Scenario: A smaller protein block changes today's kcal

- **GIVEN** the regimen from onboarding (Training 4 / 5 / 5 at 25 / 30 / 10 g)
- **WHEN** the user changes Protein from 25 to 20 g on My regimen
- **THEN** the Training day card shows "~1580 kcal"
- **AND** on Nutrition today, after +1 on Protein, the estimate shows
  "92 / 1580 kcal · 20 g protein"
- **VERIFY** flow `.maestro/regimen/block-size.yaml`

#### Scenario: An empty or zero block size isn't saved

- **GIVEN** Protein at 25 g
- **WHEN** the user clears the field, then types 0
- **THEN** the field shows "Enter 1 to 100 g" each time
- **AND** after leaving My regimen and opening it again, Protein shows 25 g
- **VERIFY** flow `.maestro/regimen/block-size-invalid.yaml`

### Requirement: Editing a day type

Tapping a day type card SHALL open the Edit day type sheet with its name and protein, carb
and fat steppers, each with its grams, and the day's kcal. Save SHALL store the targets, which
apply from today. Training and Rest SHALL have no Delete and no name field.

#### Scenario: Raising Training's protein updates the card and today's target

- **GIVEN** the regimen from onboarding, on a Training day
- **WHEN** the user opens the Training day card, taps + on Protein and taps Save
- **THEN** the sheet showed "5" and "125 g" for Protein and "~1780 kcal" before Save
- **AND** the Training day card shows "5 P" and "~1780 kcal"
- **AND** Nutrition today's Protein shows "0 / 5"
- **AND** the Training sheet had no Delete button
- **VERIFY** flow `.maestro/regimen/edit-day-type.yaml`

#### Scenario: Cancel leaves the day type as it was

- **GIVEN** the Training day at 4 / 5 / 5
- **WHEN** the user opens its sheet, taps + on Protein, then Cancel
- **THEN** the card still shows "4 P" and "~1670 kcal"
- **VERIFY** flow `.maestro/regimen/edit-day-type.yaml`

### Requirement: Adding a day type

"+ New day type" SHALL open the Edit day type sheet empty, with Save enabled only once the
name has 1 to 24 characters and isn't another day type's name, ignoring letter case. The new
type SHALL be listed after the existing ones.

#### Scenario: Adding "Refeed" lists it with its kcal

- **GIVEN** the regimen from onboarding
- **WHEN** the user taps "+ New day type", types "Refeed", sets 4 P, 8 C and 2 F, and taps Save
- **THEN** a Refeed card shows "4 P", "8 C", "2 F" and "~1770 kcal", after Rest day
- **VERIFY** flow `.maestro/regimen/new-day-type.yaml`

#### Scenario: A missing or taken name keeps Save disabled

- **GIVEN** the New day type sheet
- **WHEN** the name is empty, and then "rest"
- **THEN** Save is disabled both times, and with "rest" the sheet says
  "You already have a day type called Rest"
- **VERIFY** flow `.maestro/regimen/new-day-type.yaml`

### Requirement: Deleting a day type

Delete on a custom day type's sheet SHALL ask first. Deleting SHALL move the weekdays
scheduled with it to Rest and, if today uses it, today to Rest's targets. Past days SHALL keep
their targets.

#### Scenario: Deleting Refeed moves its weekday to Rest

- **GIVEN** a day type "Refeed" scheduled on Saturday
- **WHEN** the user opens Refeed's sheet and taps Delete
- **THEN** a dialog asks "Delete “Refeed”?" and says "Days in your schedule with this type
  switch to Rest day. Past days keep their goal. This can’t be undone."
- **AND** Cancel closes it and the Refeed card is still there
- **AND** after Delete, the Refeed card is gone and Saturday shows R
- **VERIFY** flow `.maestro/regimen/delete-day-type.yaml`

#### Scenario: Past days keep a deleted type's target

- **GIVEN** yesterday's target was Refeed 4 / 8 / 2, and today is Refeed too
- **WHEN** Refeed is deleted
- **THEN** yesterday's target is still 4 / 8 / 2
- **AND** today's target is Rest's
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest` and the unit test
  `RegimenRepositoryImplTest`: Maestro can't move the emulator's date)

### Requirement: Weekly schedule

Tapping a weekday SHALL move it on to the next day type in the list, wrapping around after the
last, and SHALL save at once.

#### Scenario: Tapping Tuesday makes it Training, and it's kept

- **GIVEN** the schedule with Tuesday Rest and day types Training and Rest only
- **WHEN** the user taps Tuesday
- **THEN** Tuesday shows T
- **AND** it still shows T after leaving My regimen and opening it again
- **AND** tapping it again shows R
- **VERIFY** flow `.maestro/regimen/schedule.yaml`

### Requirement: Last meal time

The last meal time SHALL be set with a time picker and kept. Once set, Nutrition today SHALL
show "Last meal by" and the time next to the day chip.

#### Scenario: Setting 17:30 shows it on Nutrition today

- **GIVEN** no last meal time set, and the phone on 24-hour time
- **WHEN** the user taps Last meal by on My regimen, picks 17:30 and confirms
- **THEN** Last meal by shows "17:30"
- **AND** Nutrition today shows "Last meal by 17:30" next to the day chip
- **VERIFY** flow `.maestro/regimen/eating-window.yaml`

### Requirement: My regimen in grams

In Calories and macros, My regimen's day type cards SHALL show each macro's target in grams
(blocks × block size) instead of blocks, with the same kcal. Block size SHALL stay, with a
note that day type targets are counted in blocks of these sizes.

#### Scenario: Day type cards show grams and the same kcal

- **GIVEN** onboarding finished with Training 4 / 5 / 5 blocks and Rest 4 / 4 / 4 at
  25 / 30 / 10 g per block (helper `.maestro/_peak/start-on-nutrition.yaml`), and Tracking
  set to Calories and macros (helper `.maestro/_peak/use-macros.yaml`)
- **WHEN** the user opens My regimen from the day chip's "Edit my regimen"
- **THEN** the Training day card shows "100 g P", "150 g C", "50 g F" and "~1670 kcal"
- **AND** the Rest day card shows "100 g P", "120 g C", "40 g F" and "~1430 kcal"
- **AND** Block size still shows Protein 25 g, Carbs 30 g and Fat 10 g, with "Day type
  targets are counted in blocks of these sizes."
- **VERIFY** flow `.maestro/regimen/overview-macros.yaml`

### Requirement: Soft block chips and training days

My regimen's block chips SHALL be soft tinted pills in their macro's colours, and training days
in the weekly schedule SHALL be circles in the activity tint, in light and dark theme.

#### Scenario: Block chips are soft pills

- **GIVEN** the regimen with Training at 4 / 5 / 5 blocks
- **WHEN** My regimen is shown in light theme and in dark theme
- **THEN** Training's chips "4 P", "5 C" and "5 F" are fully rounded, in the protein, carb and fat
  soft tints with their text colours, faint in dark theme
- **VERIFY** manual (colour and shape from the previews and the device's screenshot
  `block-size-1580` of `.maestro/regimen/block-size.yaml`); contrast by `DataColorsTest`

#### Scenario: Training days use the activity tint

- **GIVEN** the default schedule (training Monday, Wednesday, Friday and Sunday)
- **WHEN** My regimen is shown in light theme and in dark theme
- **THEN** those four days' circles are the activity soft tint with its text colour, the same as
  training on Home, and the other days stay neutral
- **VERIFY** manual (colour from the previews and the device's screenshot `block-size-1580` of
  `.maestro/regimen/block-size.yaml`)
