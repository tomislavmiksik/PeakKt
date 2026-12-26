## ADDED Requirements

### Requirement: The day of an opened photo

An opened photo SHALL show what was measured on its day, in the person's units, and the day's other photos, each with
its side. Tapping another photo SHALL open it in the same sheet. Without measurements that day it SHALL say so.

#### Scenario: An opened photo shows its day

- **GIVEN** a weight of 94.6 kg, a waist of 98.5 cm, a Front and a Side photo on yesterday, and 94.1 kg today
- **WHEN** the person opens the Front photo
- **THEN** On this day reads Weight "94.6 kg" and Waist "98.5 cm", and shows the Side photo
- **AND WHEN** they tap the Side photo, it opens large, with the same values and the Front photo
- **VERIFY** flow `.maestro/progress-photos/photo-day.yaml`

#### Scenario: Changing the date changes the day

- **GIVEN** the Side photo of yesterday opened, with yesterday's 94.6 kg and a Front photo
- **WHEN** the person changes its date to today
- **THEN** On this day reads Weight "94.1 kg", without a waist and without other photos
- **VERIFY** flow `.maestro/progress-photos/photo-day.yaml`

#### Scenario: A day without measurements

- **GIVEN** a photo from 56 days ago, and no measurements that day
- **WHEN** the person opens it
- **THEN** On this day reads "No measurements on this day."
- **VERIFY** flow `.maestro/progress-photos/photo-day-nothing.yaml`
