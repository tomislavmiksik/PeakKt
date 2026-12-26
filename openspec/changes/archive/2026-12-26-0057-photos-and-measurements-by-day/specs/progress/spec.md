## ADDED Requirements

### Requirement: Photos on the histories

Weight history SHALL mark the weeks with photos and, in an opened week, the days with photos. Measurement history SHALL
mark the entries with photos on their day. Tapping a day's mark SHALL open its photos over the history, and closing
them SHALL return to it. A day without photos SHALL have no mark.

#### Scenario: Opening a day's photos from Weight history

- **GIVEN** a weigh-in with a Front and a Side photo on yesterday, and a weigh-in without photos today
- **WHEN** the person opens Weight history and yesterday's week
- **THEN** the week and yesterday have a photo mark, and today has none
- **AND WHEN** they tap yesterday's mark, the Front photo opens with 94.6 kg and the Side photo under it
- **AND WHEN** they go back, Weight history shows with the week still open
- **VERIFY** flow `.maestro/progress/history-photos-weight.yaml`

#### Scenario: Opening a day's photos from Measurement history

- **GIVEN** a waist of 98.5 cm with a Front and a Side photo on yesterday
- **WHEN** the person opens Measurement history and taps the entry's photo mark
- **THEN** the Front photo opens with Waist "98.5 cm"
- **AND WHEN** they go back and tap the entry itself, its dialog opens to change it
- **VERIFY** flow `.maestro/progress/history-photos-measurements.yaml`

#### Scenario: Deleting a day's photos from a history

- **GIVEN** the Front photo of yesterday opened from Measurement history, with a Side photo on the same day
- **WHEN** the person deletes both
- **THEN** the entry has no photo mark any more, and its waist stays 98.5 cm
- **VERIFY** flow `.maestro/progress/history-photos-measurements.yaml`
