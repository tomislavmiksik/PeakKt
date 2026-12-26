## ADDED Requirements

### Requirement: A period before the first entry

When the period in the date bar ends before the first weigh-in, the weight card and Weight history SHALL say that there
are no weigh-ins in this period, and when it ends before the first body measurement the Measurements card SHALL say the
same of measurements. "No weigh-ins yet" and "No measurements yet" SHALL show only when there are none on any day.

#### Scenario: No weigh-ins in this period

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today as the only one
- **WHEN** the person picks yesterday as the period's last day
- **THEN** the weight card reads "No weigh-ins in this period." with Log weight
- **AND WHEN** they pick yesterday in Weight history, it reads "No weigh-ins in this period." too
- **VERIFY** flow `.maestro/progress/period-before-first.yaml`

#### Scenario: No measurements in this period

- **GIVEN** a waist of 98.5 cm today as the only body measurement
- **WHEN** the person picks yesterday as the last day of Progress's period
- **THEN** the Measurements card reads "No measurements in this period." with Add measurements
- **AND WHEN** they go forward to today, Waist reads "98.5 cm"
- **VERIFY** flow `.maestro/progress/period-before-first.yaml`

#### Scenario: Nothing logged on any day

- **GIVEN** a weigh-in today and no body measurements
- **WHEN** the person picks yesterday as the last day of Progress's period
- **THEN** the Measurements card still reads "No measurements yet" with its advice
- **AND** with body measurements but no weigh-ins at all, the weight card reads "No weigh-ins yet" (checked by
  `ProgressModelsTest`: onboarding always saves a weigh-in)
- **VERIFY** flow `.maestro/progress/period-before-first.yaml`

### Requirement: Progress remembers its period

Progress SHALL come back on the period it showed after Android ended Peak in the background, as the history screens do.
A period that ended today SHALL end on the new today when Peak comes back on a later day; one that ended on an earlier
day SHALL stay on it.

#### Scenario: Android ends Peak in the background

- **GIVEN** Progress on 1Y ending yesterday
- **WHEN** the person goes to the Home screen, Android ends Peak to free memory, and they open Peak again
- **THEN** Progress shows the same dates, and 1Y is picked in the date's dialog
- **VERIFY** flow `.maestro/progress/period-remembered.yaml`

#### Scenario: Peak comes back on a later day

- **GIVEN** Progress on 1M ending today, and Android ended Peak in the background
- **WHEN** the person opens Peak the next day
- **THEN** Progress shows 1M ending on the new day
- **AND** a period that ended on an earlier day still ends there
- **VERIFY** manual (a flow can't change the phone's date); checked by `ProgressViewModelTest`
