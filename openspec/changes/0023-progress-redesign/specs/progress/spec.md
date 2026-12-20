# Spec delta: progress

## MODIFIED Requirements

### Requirement: Weight card

Progress SHALL show the 7-day average weight as the headline with the latest weigh-in and its
day under it, a weight chart (see "Weight chart"), and soft tinted tiles for Change and Per week
over the chosen range, To goal (with a goal weight) and Body fat (with a body fat entry). Home's
weight card and Profile's header card SHALL use the same weigh-ins, and Home's weight card SHALL
open the Progress tab.

#### Scenario: Logging a weigh-in fills Progress, Home and Profile

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today, Health Connect permissions
  denied, a goal weight of 90.0 kg saved in Profile (its sheet starts at "94") and weight in kg
- **WHEN** the person taps New measurement, types weight "94.2" and body fat "21.8", and taps
  Save, which replaces today's 94.1
- **THEN** the sheet closes, "Measurement saved" shows, and the weight card reads "94.2 kg",
  with the tiles To goal "4.2 kg" and Body fat "21.8 %", and the chart's legend "Goal 90.0 kg"
- **AND** Home's weight card reads "94.2 kg", and tapping it opens the Progress tab
- **AND** Profile's header card reads "94.2 kg · goal 90.0 kg" after the height
- **AND** after the app restarts, Progress still reads "94.2 kg"
- **VERIFY** flow `.maestro/progress/log-weight.yaml`

#### Scenario: Trend, change and per week from a month of weigh-ins

- **GIVEN** weigh-ins on 20 Nov 2026 to 19 Dec 2026, every other day, falling evenly from
  97.0 kg to 94.0 kg, and today 19 Dec 2026
- **WHEN** Progress shows the weight card on 1M
- **THEN** the headline reads the mean of the weigh-ins on 13 to 19 Dec, the trend line
  passes through each day's 7-day average, Change reads the trend on 19 Dec minus the trend
  on 20 Nov with a minus sign, and Per week reads that change spread over the 29 days, × 7
- **AND** with only weigh-ins less than 7 days apart in the range, Change and Per week read "–"
- **VERIFY** manual (a flow can't put past weigh-ins on the emulator yet: seeding Health
  Connect is open in AGENTS.md); checked by `WeightChartModelTest` and the card's previews

### Requirement: Measurements card

Progress SHALL show waist, chest, arms and thighs, each on a row with a tinted marker, its latest
value, the change since the one before and, with two or more entries, a small trend line of its
entries, and the date of the latest entry; without any, it SHALL show "No measurements yet" with
Add measurements.

#### Scenario: Logging measurements, and Undo

- **GIVEN** Progress with one weigh-in and no measurements, Health Connect permissions denied,
  lengths in cm
- **WHEN** the person taps New measurement, types waist "98.5" and chest "108", and taps Save
- **THEN** the measurements card reads Waist "98.5 cm" and Chest "108.0 cm", Arms and Thighs
  "–", and "last" with today's date
- **AND WHEN** they tap Undo on "Measurement saved", the card is back to "No measurements yet"
- **VERIFY** flow `.maestro/progress/log-measurements.yaml`

#### Scenario: A body part with several entries shows its trend line

- **GIVEN** waist entries of 98.0 cm on 21 Nov, 96.5 cm on 5 Dec and 95.0 cm on 19 Dec
- **WHEN** Progress shows the measurements card
- **THEN** the Waist row reads "95.0 cm" and "−1.5", with a small falling line of the three
  entries; a body part with one entry shows no line
- **VERIFY** manual (past entries can't be logged in a flow until the date switcher's change);
  checked by `ProgressModelsTest` and the card's previews

## ADDED Requirements

### Requirement: Weight chart

The weight card SHALL draw every daily weigh-in as a faint point and the 7-day average as a
smooth line across the chosen range (1M, 3M, 1Y or All; 3M first), with a weight axis, a date
axis, the goal weight as a dashed line when a goal is set, and a legend. Tapping or dragging on
the chart SHALL show the nearest weigh-in's day, weight and 7-day average above it. TalkBack
SHALL read a summary of the range instead of the drawing.

#### Scenario: One weigh-in asks for more, and the ranges switch

- **GIVEN** a fresh install that finished onboarding with weight "94.1" kg on About you and
  Health Connect permissions denied, so Peak holds that one weigh-in
- **WHEN** the person opens Progress
- **THEN** 3M is selected, the chart shows one point and "Log a few more weigh-ins to see your
  trend", and Change and Per week read "–"
- **AND WHEN** they tap 1Y, 1Y is selected and 3M isn't, and the hint and "94.1 kg" stay
- **AND WHEN** they open Home and come back to Progress, 1Y is still selected
- **VERIFY** flow `.maestro/progress/chart-ranges.yaml`

#### Scenario: Tapping the chart reads a day

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today
- **WHEN** the person taps the chart
- **THEN** the line above the chart reads "Today · 94.1 kg · average 94.1 kg"
- **AND WHEN** they tap the weight card's title, outside the chart, the line goes back to the
  range's dates
- **VERIFY** flow `.maestro/progress/chart-read-day.yaml`

#### Scenario: No weigh-in in the chosen range

- **GIVEN** weigh-ins only on 1 to 20 Aug 2026, and today 19 Dec 2026
- **WHEN** Progress shows the chart on 1M
- **THEN** the chart area reads "No weigh-ins in the last month" and the range chips stay, and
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
