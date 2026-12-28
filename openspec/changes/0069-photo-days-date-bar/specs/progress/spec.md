# Spec delta: progress

## ADDED Requirements

### Requirement: All on Measurement history

On All, Measurement history's date bar and the band in its calendar SHALL start on the first day it can list for the
chosen body part: that part's first entry or the first day with a photo, whichever is earlier. No listed day SHALL lie
outside the dates in the bar. The first entry, the chart and the change SHALL still count entries only.

#### Scenario: The dates with only photos

- **GIVEN** no body measurements, and a Front photo on the day 20 days ago as the only one
- **WHEN** the person opens Measurement history from Progress
- **THEN** the date bar reads that day to today, such as "Dec 8 – Dec 28", and the day has a row with the photo mark
- **AND WHEN** they pick the day 25 days ago as the last day, the bar reads that day and the row is gone
- **VERIFY** flow `.maestro/progress/history-photos-dates.yaml`

#### Scenario: A photo older than the first entry

- **GIVEN** a waist and a chest logged today, no arms, and only a Front photo on yesterday
- **WHEN** the person opens Measurement history
- **THEN** the date bar reads yesterday to today, such as "Dec 27 – Dec 28", and today's entry is still the "first entry"
- **AND** it reads the same on Chest, and on Arms, which has no entries
- **VERIFY** flow `.maestro/progress/history-only-photos.yaml`

#### Scenario: The older photo deleted

- **GIVEN** a waist today, and a photo on yesterday as the only one
- **WHEN** the person deletes the photo from Measurement history
- **THEN** the date bar reads "Today"
- **VERIFY** flow `.maestro/progress/history-photos-then-measurements.yaml`
