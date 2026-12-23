## ADDED Requirements

### Requirement: Weight history

With a weigh-in, Progress's weight card SHALL open Weight history: the 7-day average, the change since the
start of the chosen range, the weight chart with its ranges, the average pace, the distance to the goal
weight and the month it would be reached at this pace, and the weeks of that range with their average,
lowest and highest weigh-in and the change from the week before. Tapping a week SHALL show its weigh-ins.

#### Scenario: Weeks with their averages

- **GIVEN** a Peak export imported with 94.1 kg on the last 6 days, 95.5 kg on the 7 days before, and
  94.1 kg today, and no goal weight
- **WHEN** the person taps Weight history on Progress's weight card
- **THEN** the average reads "94.1 kg", the change "−1.4 kg" with the day it started, and the newest week
  is first with its average and number of weigh-ins
- **AND** Average pace shows the loss per week in percent, and To goal and At this pace read "–"
- **AND WHEN** they tap the oldest week, its weigh-ins show, each with its day and "95.5 kg"
- **AND WHEN** they tap Back, Progress shows
- **VERIFY** flow `.maestro/progress/weight-history.yaml`

#### Scenario: Pace and goal date

- **GIVEN** a weight falling 0.5 kg a week for 8 weeks to 94.0 kg, and a goal of 90.0 kg
- **WHEN** Weight history shows 3M
- **THEN** the average pace reads the weekly change as a percentage of the starting weight with a minus
  sign, To goal "4.0 kg", and At this pace the month 8 weeks from now
- **AND** with a weight that rises, or no goal weight, At this pace reads "–"
- **VERIFY** manual (needs 8 weeks of weigh-ins and today's date); checked by `WeightHistoryTest`

#### Scenario: Logging a weight from the history

- **GIVEN** Weight history with today's 94.1 kg
- **WHEN** the person taps Log weight, types "93.0" and taps Save
- **THEN** Progress shows with the new average, and Weight history has it too
- **VERIFY** flow `.maestro/progress/weight-history-log.yaml`

### Requirement: Measurement history

With a body measurement, Progress's measurements card SHALL open Measurement history: waist, chest, arms
or thighs, with the latest value, the change since the start of the chosen range (3M, 6M or All), the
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
