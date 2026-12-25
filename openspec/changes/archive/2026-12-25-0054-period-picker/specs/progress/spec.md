## RENAMED Requirements

- FROM: `### Requirement: Date switcher on Progress`
- TO: `### Requirement: Date bar on Progress`

## MODIFIED Requirements

### Requirement: Measurements card

Progress SHALL show waist, chest, arms and thighs, each on a row with a tinted name, its latest
value up to the end of the period in the date bar, the change since the first entry of that period, and the
date of the latest entry; tapping a row with two or more entries in the period SHALL open a chart of them with
each value and day written out (one row open at a time). Without any entries it SHALL show "No measurements yet" with Add
measurements.

#### Scenario: Logging measurements, and Undo

- **GIVEN** Progress with one weigh-in and no measurements, Health Connect permissions denied,
  lengths in cm
- **WHEN** the person taps New measurement, types waist "98.5" and chest "108", and taps Save
- **THEN** the measurements card reads Waist "98.5 cm" and Chest "108.0 cm", Arms and Thighs
  "–", and "last" with today's date
- **AND WHEN** they tap Undo on "Measurement saved", the card is back to "No measurements yet"
- **VERIFY** flow `.maestro/progress/log-measurements.yaml`

#### Scenario: A body part's row opens a labelled chart

- **GIVEN** waist entries of 99.0 cm on 7 Nov, 97.5 cm on 21 Nov, 95.5 cm on 5 Dec and 94.0 cm
  on 19 Dec
- **WHEN** Progress shows 3M and the person taps the Waist row
- **THEN** it reads "94.0 cm" and "−5.0", and a chart opens under it with the four points, each
  value written above its point and each day ("7 Nov" … "19 Dec") below
- **AND WHEN** they tap the Chest row, the Waist chart closes; a body part with one entry doesn't
  open
- **VERIFY** flow `.maestro/progress/measurement-chart.yaml` (logs two entries, today and
  yesterday, through the sheet's day); the layout with more entries is checked by the card's
  previews

#### Scenario: Both cards follow the period

- **GIVEN** a waist of 99.0 cm two days ago, 98.5 cm yesterday and 98.0 cm today, and a weigh-in today
- **WHEN** Progress shows 3M
- **THEN** Waist reads "98.0 cm" and "−1.0"
- **AND WHEN** the person picks Range from yesterday to today, Waist reads "98.0 cm" and "−0.5"
- **AND WHEN** they pick yesterday as the last day of 3M, Waist reads "98.5 cm" and "−0.5", and the weight card asks
  for a weigh-in
- **VERIFY** flow `.maestro/progress/period-both-cards.yaml`

### Requirement: New measurement sheet

The sheet SHALL save to the day it shows, today at first, which the person can change to an earlier one in the
calendar. It SHALL take the weight with a − / + stepper or typing, an optional body fat, and
optional waist, chest, arm and thigh, in the person's units, and store them in metric. Values out
of range SHALL show an inline error and keep Save disabled; Cancel SHALL store nothing.

#### Scenario: Weight in pounds and lengths in inches

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today, Health Connect permissions
  denied, weight in lb and height in ft and in
- **WHEN** the person opens New measurement, types weight "207.5" and waist "38.5", and taps
  Save, which replaces today's weigh-in
- **THEN** the weight card reads "207.5 lb", Waist reads "38.5 in", and Home's weight card
  "207.5 lb"
- **AND** after switching weight to kg and height to cm in Profile's Units dialog, Progress
  reads "94.1 kg" and Waist "97.8 cm"
- **VERIFY** flow `.maestro/progress/units.yaml`

#### Scenario: Invalid values keep Save disabled

- **GIVEN** the New measurement sheet with weight in kg and lengths in cm
- **WHEN** the person types weight "12"
- **THEN** "Enter 30–300 kg" shows under weight, in the error colour, and Save is disabled
- **AND** with weight "94.2" and body fat "80", "Enter 3–60 %" shows under body fat and Save
  stays disabled
- **AND** with body fat cleared, both errors are gone and Save is enabled
- **VERIFY** flow `.maestro/progress/invalid.yaml`

#### Scenario: The sheet starts on today, whatever Progress shows

- **GIVEN** Progress on a period that ended yesterday
- **WHEN** the person taps New measurement
- **THEN** the day reads "Today"
- **VERIFY** flow `.maestro/progress/log-past-day.yaml`

### Requirement: Weight chart

The weight card SHALL draw every daily weigh-in as a faint point and the 7-day average as a
smooth line across the period in the date bar (1M, 3M, 1Y, All or a range; 3M first), with a weight axis, a date
axis, the goal weight as a dashed line when a goal is set, and a legend. Tapping or dragging on
the chart SHALL show the nearest weigh-in's day, weight and 7-day average above it. TalkBack
SHALL read a summary of the range instead of the drawing.

#### Scenario: One weigh-in asks for more, and the ranges switch

- **GIVEN** a fresh install that finished onboarding with weight "94.1" kg on About you and
  Health Connect permissions denied, so Peak holds that one weigh-in
- **WHEN** the person opens Progress
- **THEN** 3M is selected in the date's dialog, the chart shows one point and "Log a few more weigh-ins to see your
  trend", and Change and Per week read "–"
- **AND WHEN** they tap 1Y there, 1Y is selected and 3M isn't, and the hint and "94.1 kg" stay
- **AND WHEN** they open Home and come back to Progress, 1Y is still selected
- **VERIFY** flow `.maestro/progress/chart-ranges.yaml`

#### Scenario: Tapping the chart reads a day

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today
- **WHEN** the person taps the chart
- **THEN** the line above the chart reads "Today · 94.1 kg · average 94.1 kg"
- **AND WHEN** they tap the weight card's title, outside the chart, that line is empty again
  and the date bar still reads the period
- **VERIFY** flow `.maestro/progress/chart-read-day.yaml`

#### Scenario: No weigh-in in the chosen range

- **GIVEN** weigh-ins only on 1 to 20 Aug 2026, and today 19 Dec 2026
- **WHEN** Progress shows the chart on 1M
- **THEN** the chart area reads "No weigh-ins in the last month" and the date bar stays, and
  on 1Y the August weigh-ins show
- **VERIFY** manual (needs past weigh-ins, see above); checked by `WeightChartModelTest` and
  the chart's previews

#### Scenario: TalkBack reads the chart as text

- **GIVEN** the month of weigh-ins above and a goal of 90.0 kg, on 1M
- **WHEN** TalkBack focuses the chart
- **THEN** it reads "Weight, last month: 97.0 kg on 20 Nov to 94.0 kg on 19 Dec, lowest
  94.0 kg, highest 97.0 kg, goal 90.0 kg" (the first and last weigh-ins, and the range's lowest
  and highest)
- **VERIFY** manual (TalkBack on a device); the text is checked by `WeightChartModelTest`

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

### Requirement: Home's weight card opens Progress at the top

Tapping Home's weight card SHALL open the Progress tab scrolled to the top, so the weight
card's headline shows, keeping the chosen period. The bottom bar's Progress tab SHALL
come back where the person left it.

#### Scenario: The weight card brings Progress back to the top

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today and Health Connect permissions
  denied, a weigh-in of 94.2 kg saved through New measurement, and Progress scrolled down to
  the tiles under the chart
- **WHEN** the person taps Home in the bottom bar, then Home's weight card
- **THEN** the Progress tab opens at the top, and the weight card's headline reads "94.2 kg"
- **VERIFY** flow `.maestro/progress/log-weight.yaml`

#### Scenario: The bottom bar keeps Progress where it was

- **GIVEN** Progress scrolled down to the Measurements card
- **WHEN** the person taps Home in the bottom bar, then Progress in the bottom bar
- **THEN** Progress still shows the Measurements card where it was
- **VERIFY** manual (Navigation's saved tab state, which this change doesn't touch: only Home's
  weight card asks for the scroll to the top)

### Requirement: Weight history

With a weigh-in, Progress's weight card SHALL open Weight history: the 7-day average, the change since the
start of the period in its date bar (1M, 3M, 1Y or All, 3M at first), the weight chart, the average pace, the distance to the goal
weight and the month it would be reached at this pace, and the weeks of that period with their average,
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

#### Scenario: Another period on Weight history

- **GIVEN** the export above, with 94.1 kg on the last 6 days and today
- **WHEN** the person opens Weight history, taps the date and All
- **THEN** both arrows are off
- **AND WHEN** they pick yesterday in the calendar, the period ends yesterday and the average reads "94.3 kg",
  that of the 7 days up to yesterday
- **VERIFY** flow `.maestro/progress/weight-history.yaml`

### Requirement: Measurement history

With a body measurement, Progress's measurements card SHALL open Measurement history: waist, chest, arms
or thighs, with the latest value, the change since the start of the period in its date bar (3M, 6M or All, All at first), the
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
