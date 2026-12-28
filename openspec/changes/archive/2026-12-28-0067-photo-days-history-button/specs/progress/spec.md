## MODIFIED Requirements

### Requirement: Measurement history

With a body measurement up to the last day of Progress's period, or a progress photo on any day, Progress's
measurements card SHALL open Measurement history; with neither it SHALL NOT offer it. It shows waist, chest, arms or thighs, with the latest value, the change since the start of the period in its date bar (3M, 6M or All, All at first), the
chart and every entry in it. Tapping an entry SHALL let the person change or delete it, with Undo.

#### Scenario: Changing and deleting an entry

- **GIVEN** a waist of 99.0 cm yesterday and 98.5 cm today
- **WHEN** the person opens Measurement history
- **THEN** Waist shows "98.5 cm", "−0.5 cm" with yesterday's date, and both entries, yesterday's marked
  "first entry"
- **AND WHEN** they tap yesterday's entry, type "100" and tap Save, it reads "100.0 cm" and the change
  "−1.5 cm"
- **AND WHEN** they tap today's entry and Delete, the latest is "100.0 cm" and "Measurement deleted" shows
  with Undo
- **AND WHEN** they tap Undo, "98.5 cm" is back
- **VERIFY** flow `.maestro/progress/measurement-history.yaml`

#### Scenario: A value out of range can't be saved

- **GIVEN** the dialog of a waist entry
- **WHEN** the person types "5"
- **THEN** "Enter 10–250 cm" shows and Save is disabled
- **VERIFY** flow `.maestro/progress/measurement-history.yaml`

#### Scenario: Another body part, and one without entries

- **GIVEN** waist and chest logged today, and no arms
- **WHEN** the person taps Chest in Measurement history
- **THEN** it shows the chest's value and entry
- **AND WHEN** they tap Arms, "No entries for this body part yet." shows
- **VERIFY** flow `.maestro/progress/measurement-history-parts.yaml`

#### Scenario: Another period on Measurement history

- **GIVEN** a waist of 99.0 cm yesterday and 98.5 cm today
- **WHEN** the person taps the date in Measurement history
- **THEN** 3M, 6M and All show, with All picked
- **AND WHEN** they pick yesterday in the calendar, the latest is "99.0 cm" and today's entry isn't in the list
- **VERIFY** flow `.maestro/progress/measurement-history-parts.yaml`

#### Scenario: Only photos, no body measurements

- **GIVEN** Progress with a weigh-in today, no body measurements and no photos
- **THEN** the Measurements card reads "No measurements yet" with Add measurements, and has no Measurement history
- **AND WHEN** the person saves only a Front photo on yesterday, the card reads the same and has Measurement history too,
  also when the period ends before yesterday
- **AND WHEN** they tap it, yesterday has a row with the photo mark and no value
- **VERIFY** flow `.maestro/progress/history-photos-no-measurements.yaml`

#### Scenario: The last photo deleted

- **GIVEN** the photo above as the only one, and no body measurements
- **WHEN** the person opens it from Measurement history, deletes it and goes back to Progress
- **THEN** the Measurements card has no Measurement history
- **VERIFY** flow `.maestro/progress/history-photos-no-measurements.yaml`
