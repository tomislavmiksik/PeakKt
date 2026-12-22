## MODIFIED Requirements

### Requirement: Profile and settings screen

The Home avatar SHALL open "Profile and settings", showing a header card with the avatar in a
soft tinted circle, then Goals, Nutrition, Your data (Health Connect, Import and export, Back up
to Google Drive), Preferences (Units, Language) and About cards, each with its saved value in the
person's units. Each row of Your data and Preferences SHALL start with a soft tinted circle icon.
Back SHALL return to the screen it was opened from.

#### Scenario: A new install's Profile shows the defaults

- **GIVEN** a fresh install that finished onboarding with the sample person on About you
  (186 cm, 94.1 kg), with Health Connect permissions granted, no name or goal weight saved,
  and units kg, cm and km
- **WHEN** the person taps the avatar on Home
- **THEN** "Profile and settings" shows the header card "Add your name" and "186 cm · 94.1
  kg"
- **AND** Goals shows Steps "10,000", Cardio "120 min" and Goal weight "Not set"
- **AND** Your data shows Health Connect "Connected", Import and export "CSV files, from Hevy or
  another phone" and Back up to Google Drive, in that order
- **AND** Preferences shows Units "kg · cm · km" and Language "System default"
- **AND** About shows Version "1.0.0 (build 1)" (the `VERSION_NAME` in `version.properties`)
- **AND** the screenshots show the tinted icon circles (heart, arrows, cloud, ruler, translate)
  and the avatar's soft circle, in light and dark theme (checked against the previews)
- **VERIFY** flow `.maestro/profile/overview.yaml` (needs emulator-5554's Health Connect working
  again for "Connected")

#### Scenario: My regimen opens from Profile, and Back returns

- **GIVEN** Profile and settings, opened from Home
- **WHEN** the person taps My regimen, then Back, then Back again
- **THEN** My regimen opens, the first Back returns to Profile and settings, and the second
  to Home with "Today's climb"
- **VERIFY** flow `.maestro/profile/navigation.yaml`

### Requirement: Health Connect row

The Your data card SHALL show whether Peak can read from Health Connect: Connected, which opens
Health Connect's settings, where Peak's permissions are; Not connected, with an inline Connect that asks for the
permissions; or Not installed, with Get Health Connect.

#### Scenario: Connect from Profile

- **GIVEN** Peak launched with Health Connect permissions denied
- **WHEN** the person opens Profile
- **THEN** the Health Connect row reads "Not connected" with a Connect button
- **AND WHEN** they tap Connect and allow all in Health Connect's screen, the row reads
  "Connected"
- **AND WHEN** they tap the row, Health Connect's settings open
- **VERIFY** flow `.maestro/profile/health-connect-connect.yaml`

#### Scenario: Without Health Connect, the row offers to get it

- **GIVEN** a phone without Health Connect (Android 13 emulator `peak_api33`)
- **WHEN** the person opens Profile
- **THEN** the Health Connect row reads "Not installed" with a "Get Health Connect" button
- **AND** tapping it leaves Peak for Health Connect's store page
- **VERIFY** flow `.maestro/profile/health-connect-missing.yaml` (tag `no-health-connect`)
