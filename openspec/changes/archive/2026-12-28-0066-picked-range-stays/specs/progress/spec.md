## MODIFIED Requirements

### Requirement: Date bar on Progress

Progress SHALL show the date bar (see shared-ui "Date bar" and "Month calendar") under its tabs, on the last three
months at first, with 1M, 3M, 1Y, All and Range in its dialog. Everything on Measurements SHALL follow it: the cards
use what was logged up to the period's last day, and their changes and charts what was logged in the period.

#### Scenario: Logging for yesterday

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today and weight in kg
- **WHEN** the person taps New measurement, taps its day, picks yesterday and logs weight "94.6"
- **THEN** the latest weigh-in is still today's 94.1 kg
- **AND WHEN** they pick yesterday as the period's last day, the weight card reads "94.6 kg" as yesterday's last
  weigh-in
- **AND WHEN** they tap the arrow forward, the period ends today and the latest weigh-in is 94.1 kg again
- **VERIFY** flow `.maestro/progress/log-past-day.yaml`

#### Scenario: Picking a range in the calendar

- **GIVEN** Progress with weigh-ins today and yesterday
- **WHEN** the person taps the date, taps Range, then yesterday and today,
  and taps Apply
- **THEN** the dialog closes, the bar reads yesterday's
  and today's dates, and only Range is selected in the dialog
- **AND WHEN** they tap 3M there, 3M is selected again
- **VERIFY** flow `.maestro/progress/chart-custom-range.yaml`

#### Scenario: From a picked range back to a preset

- **GIVEN** Progress on a range picked with Range of only yesterday, which reads "Yesterday"
- **WHEN** the person taps 3M in the date's dialog
- **THEN** the period is the last three months up to today, and the arrow forward is off
- **VERIFY** flow `.maestro/progress/picked-range-to-preset.yaml`

### Requirement: Progress remembers its period

Progress SHALL come back on the period it showed after Android ended Peak in the background, as the history screens do.
1M, 3M, 1Y and All that ended today SHALL end on the new today when the day turns, with Peak open or when it comes back;
one that ended on an earlier day SHALL stay on it. A range picked by hand SHALL keep its first and last day.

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

#### Scenario: A picked range comes back on its dates

- **GIVEN** Progress on a range picked with Range, from yesterday to today
- **WHEN** the person goes to the Home screen, Android ends Peak, and they open Peak again
- **THEN** Progress shows the same two dates, and Range is picked in the date's dialog
- **VERIFY** flow `.maestro/progress/picked-range-remembered.yaml`

#### Scenario: A picked range stays when the day turns

- **GIVEN** Progress on a range picked with Range, from Dec 20 to today, Dec 24
- **WHEN** the person opens Peak on Dec 25, still open since the day before or ended by Android meanwhile
- **THEN** Progress still shows Dec 20 to Dec 24, and the arrow forward is on
- **AND WHEN** they tap the arrow forward, it shows Dec 21 to Dec 25
- **AND** 1M, 3M, 1Y and All that ended on Dec 24 end on Dec 25
- **VERIFY** manual (a flow can't change the phone's date); checked by `ProgressViewModelTest` and `PeriodSelectionTest`
