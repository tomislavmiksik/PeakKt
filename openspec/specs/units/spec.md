# units Specification

## Purpose

Units: the person's unit for weight (kg or lb), height (cm, or feet and inches) and distance (km
or mi), each set on its own, and how values are shown and typed in them. Data is always stored
in metric.

## Requirements

### Requirement: Unit settings

Peak SHALL store three unit settings, each chosen on its own: weight (kg or lb), height (cm, or
feet and inches) and distance (km or mi), with kg, cm and km for a new install. Changing one
SHALL leave the other two as they are.

#### Scenario: A new install uses kg, cm and km

- **GIVEN** a new install that finished onboarding
- **WHEN** the person opens Home
- **THEN** weight is in kg, height in cm and distance in km
- **VERIFY** manual (`UserRepositoryImplTest` and `PeakPreferencesDataSourceTest`: a missing user and a missing distance setting read as kg, cm and km; Home has no Health Connect data on the test emulator to show a weight or distance)

#### Scenario: Each unit is chosen on its own

- **GIVEN** kg, cm and km
- **WHEN** weight is set to lb
- **THEN** weight is in lb, and height is still in cm and distance in km
- **AND WHEN** distance is set to mi, weight is still in lb and height in cm
- **AND WHEN** height is set to ft and in, then back to cm, weight and distance don't change
- **AND** the settings are still there after the app restarts
- **VERIFY** manual (`UserRepositoryImplTest` and `PeakPreferencesDataSourceTest`; nothing on screen changes the settings until Profile in TOM-114)

### Requirement: Showing weight, height and distance

Weight, height and distance SHALL be shown in their units: weight to 0.1 kg or 0.1 lb, height in
whole centimetres or in feet and whole inches, and distance to 0.1 km or 0.1 mi, halves rounding
up. Data SHALL stay stored in metric.

#### Scenario: Home's weight card in pounds

- **GIVEN** a 7-day average weight of 94.1 kg, 0.7 % lower than the week before, and weight in lb
- **WHEN** Home shows the weight card
- **THEN** it reads "207.5 lb −0.7 %"
- **AND** with weight in kg it reads "94.1 kg −0.7 %"
- **VERIFY** manual (`UnitFormatTest`, `HomeViewModelTest` and the card's lb preview; flows can't seed Health Connect weights yet)

#### Scenario: The climb card's distance in miles

- **GIVEN** 7.5 km walked today and distance in mi
- **WHEN** Home shows the climb card
- **THEN** the distance reads "4.7 mi"
- **AND** with distance in km it reads "7.5 km"
- **VERIFY** manual (`UnitFormatTest`, `HomeViewModelTest` and the card's mi preview; flows can't seed Health Connect steps yet)

#### Scenario: A height in feet and inches

- **GIVEN** heights of 186 cm and 182.5 cm, and height in ft and in
- **WHEN** they are shown
- **THEN** 186 cm reads "6 ft 1 in" and 182.5 cm reads "6 ft 0 in", never "5 ft 12 in"
- **AND** with height in cm they read "186 cm" and "183 cm"
- **VERIFY** manual (`UnitFormatTest`; no screen shows a height until Profile in TOM-114)

### Requirement: Typed values are stored in metric

A weight or height typed in lb or in feet and inches SHALL be stored in metric, unrounded, so
that showing it again in the same unit gives back what was typed.

#### Scenario: A weight typed in pounds comes back the same

- **GIVEN** weight in lb
- **WHEN** 207.5 lb is typed and saved
- **THEN** 94.12 kg is stored (unrounded)
- **AND** it shows as "207.5 lb" again, and as "94.1 kg" with weight in kg
- **AND** every weight from 20.0 to 300.0 kg in steps of 0.1 shows the same after kg → lb → kg
- **VERIFY** manual (`UnitConverterTest`; no screen takes a typed weight until TOM-114)

#### Scenario: A height typed in feet and inches

- **GIVEN** height in ft and in
- **WHEN** 6 ft 1 in is typed and saved
- **THEN** 185.42 cm is stored, and it reads "6 ft 1 in" in ft and in and "185 cm" in cm
- **AND** 5 ft 12 in is refused, and inches accept 0 to 11
- **VERIFY** manual (`UnitConverterTest`; no screen takes a typed height until TOM-114)
