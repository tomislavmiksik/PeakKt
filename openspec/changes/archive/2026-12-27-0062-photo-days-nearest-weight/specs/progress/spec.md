## ADDED Requirements

### Requirement: Days with only photos

Measurement history SHALL also list the days that have photos and no entry for the chosen body part, with the photo mark
and without a value. Tapping such a row SHALL open the day's photos. A day SHALL be one row. These days SHALL NOT count as
entries: the chart, the first entry and the change leave them out. Weight history SHALL list weigh-ins only.

#### Scenario: A day with only photos in Measurement history

- **GIVEN** a waist of 98.5 cm and a chest of 108 cm today, and only a Front photo on yesterday
- **WHEN** the person opens Measurement history
- **THEN** yesterday has a row with the photo mark and no value, the latest is "98.5 cm" without a change, and today's
  entry is still the "first entry"
- **AND WHEN** they tap yesterday's row, the Front photo opens
- **AND WHEN** they tap Chest, yesterday's row is there too; and under Arms, with "No entries for this body part yet."
- **VERIFY** flow `.maestro/progress/history-only-photos.yaml`

#### Scenario: Measurements added to a day with photos, and deleted again

- **GIVEN** the day with only a photo above
- **WHEN** the person logs a waist of 99 cm on it
- **THEN** Measurement history has one row for it, with "99.0 cm" and the photo mark, and the change reads "−0.5 cm"
- **AND WHEN** they delete that entry, the row stays with the photo mark and without a value
- **AND WHEN** they open it and delete the photo, the row is gone
- **VERIFY** flow `.maestro/progress/history-photos-then-measurements.yaml`
