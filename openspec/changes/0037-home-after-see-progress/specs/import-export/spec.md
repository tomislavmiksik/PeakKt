## ADDED Requirements

### Requirement: Home after See it on Progress

See it on Progress SHALL leave the import when it opens Progress, so that Home in the bottom bar
opens Home afterwards, not the import's Done screen.

#### Scenario: Home opens Home after See it on Progress

- **GIVEN** a fresh install with Health Connect permissions denied and 94.1 kg today, that
  imported 9 days from `hevy-measurements.csv` and is on Done
- **WHEN** the person taps See it on Progress and then Home in the bottom bar
- **THEN** Progress shows the 7-day average of 91.4 kg, and then Home shows, with its tab
  selected and no Done screen
- **AND** Progress in the bottom bar opens Progress again, with 91.4 kg
- **VERIFY** flow `.maestro/import-export/hevy-progress-then-home.yaml`
