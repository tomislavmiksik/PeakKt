# progress Specification

## Purpose

The Progress tab: weigh-ins, body fat and body measurements logged in Peak or read from Health
Connect, shown as a weekly average with its trend and as the latest measurements, and the New
measurement sheet that logs them and saves weight and body fat to Health Connect.

## Requirements

### Requirement: First day on Progress

The weight typed on onboarding's About you SHALL be Peak's first weigh-in, so after onboarding
the Progress tab SHALL open on the weight card with it. While Peak holds no weigh-in and no
measurement, the Progress tab SHALL show a full-screen empty state, "Your progress starts here",
with Log first weigh-in, which opens the New measurement sheet, and Add measurements.

#### Scenario: Progress opens on About you's weigh-in

- **GIVEN** a fresh install that finished onboarding with Health Connect permissions denied and
  weight "94.1" kg on About you, so Peak holds that one weigh-in
- **WHEN** the person taps Progress in the bottom bar
- **THEN** the weight card reads "94.1 kg", not labelled "Health Connect", and "Your progress
  starts here" doesn't show
- **AND WHEN** they tap New measurement, the sheet opens with "Today", an empty weight field and
  "last 94.1 kg" under it, and + fills it with "94.1"
- **AND WHEN** they tap Cancel and Discard, the weight card still reads "94.1 kg", and Home's weight card
  reads "94.1 kg"
- **VERIFY** flow `.maestro/progress/first-day.yaml`

#### Scenario: Without any weigh-in or measurement, Progress shows the empty state

- **GIVEN** Peak with no weigh-in and no measurement (onboarding always saves one, so only
  Peak's data can be in this state, not a person who went through onboarding)
- **WHEN** Progress loads
- **THEN** it is the first day: "Your progress starts here" with "Log first weigh-in" and "Add
  measurements"
- **VERIFY** manual (onboarding saves About you's weigh-in, so a flow can't reach it); the state
  is checked by `ProgressViewModelTest` ("without any measurement it is the first day") and the
  empty state's previews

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

### Requirement: Weight and body fat sync with Health Connect

While Peak may write to Health Connect, it SHALL save weight and body fat there too (one record
per day), including entries saved before; it SHALL read them from every app, all history on the
first sync, when Progress, Home or Profile opens, on pull to refresh and hourly in the
background, without counting its own twice. The latest per day wins; Health Connect wins ties.
About you's weigh-in is an ordinary entry of Peak's: a Health Connect record of the same day that
is newer wins over it, and it wins over an older one.

#### Scenario: A weigh-in saved to Health Connect comes back after Peak's data is cleared

- **GIVEN** Peak with Health Connect permissions granted and weight in kg
- **WHEN** the person logs weight "93.7" on Progress, then Peak's data is cleared and they go
  through onboarding again (Health Connect permissions still granted), leaving About you's
  weight as Peak pre-filled it
- **THEN** Progress shows the weight card labelled "Health Connect", not the first-day state
- **AND** Profile's header card reads "93.7 kg", and New measurement shows "last 93.7 kg" under
  weight
- **AND** logging "93.9" today and clearing Peak's data again gives "93.9 kg" there: the day's
  record was replaced, not added
- **VERIFY** flow `.maestro/progress/health-connect-sync.yaml`

#### Scenario: Entries saved before connecting go to Health Connect once connected

- **GIVEN** Peak with Health Connect permissions denied, and weight "93.5" logged today, so it is
  in Peak only
- **WHEN** the person connects Health Connect from Profile and allows all
- **THEN** after Peak's data is cleared and onboarding is done again, leaving About you's weight
  as Peak pre-filled it, Profile's header card reads "93.5 kg": the entry reached Health Connect
- **VERIFY** flow `.maestro/progress/health-connect-connect-later.yaml`

#### Scenario: The latest of About you's weigh-in and another app's the same day wins

- **GIVEN** About you's weigh-in of 94.1 kg today, Peak connected to Health Connect
- **WHEN** a scale app writes 93.6 kg today after it, and Peak syncs
- **THEN** today's weight and the latest weigh-in are 93.6 kg, and both entries are kept
- **AND** with the scale app's 93.6 kg written before About you's 94.1 kg instead, they are 94.1 kg
- **VERIFY** manual for flows (they can't write another app's Health Connect records);
  `MeasurementRepositoryImplTest` checks both orders

#### Scenario: A weigh-in from another app shows on Progress and Home

- **GIVEN** Peak connected to Health Connect, and a scale app that wrote 88.4 kg today and
  88.8 kg six days ago to Health Connect, with no weigh-ins in Peak
- **WHEN** the person opens Progress, or pulls to refresh it
- **THEN** the weight card reads "88.6 kg" labelled "Health Connect", and Home's weight card
  reads "88.6 kg"
- **AND** after the scale app deletes today's record, the next refresh reads "88.8 kg"
- **AND** with Peak closed, a new weigh-in from the scale app reaches Peak within the hourly
  background sync, so Home shows it on opening without a refresh
- **VERIFY** manual (flows can't write another app's Health Connect records or wait for
  WorkManager; covered by `MeasurementRepositoryImplTest` and `WeightTrendTest` with a fake
  Health Connect, and by hand on the emulator)

#### Scenario: Without write access, the entry stays in Peak with a note

- **GIVEN** Peak with Health Connect read permissions granted but weight and body fat write
  refused
- **WHEN** the person logs weight "94.2" and taps Save
- **THEN** the weight card reads "94.2 kg", and the snackbar reads "Saved in Peak. Health
  Connect didn't accept it." in the neutral style, not the error colour
- **VERIFY** flow `.maestro/progress/health-connect-write-refused.yaml`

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

#### Scenario: From a picked range back to a preset

- **GIVEN** Progress on a range picked with Range of only yesterday, which reads "Yesterday"
- **WHEN** the person taps 3M in the date's dialog
- **THEN** the period is the last three months up to today, and the arrow forward is off
- **VERIFY** flow `.maestro/progress/picked-range-to-preset.yaml`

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

### Requirement: Weekly weight advice

With the goal Lose weight, Progress on today SHALL show a banner under the weight card that
compares the 7-day averages of the last weeks: On track for losing 0.5–1% a week, Losing fast for
more than 1%, and Little or no weight loss for less than 0.5%, or than the person's own slower
pace, two weeks in a row. The loss is rounded to one decimal. Peak SHALL never change the blocks
itself.

#### Scenario: Losing 0.5–1% a week is on track

- **GIVEN** a fresh install with Health Connect denied, 94.1 kg this week (made-up weigh-ins
  imported from a file, as in every scenario here), the goal Lose weight and last week's average
  94.7 kg (0.6% more)
- **WHEN** the person opens Progress
- **THEN** the banner reads "On track: losing 0.5–1% a week. Keep your blocks as they are."
- **VERIFY** flow `.maestro/progress/advice-on-track.yaml`

#### Scenario: Losing more than 1% suggests a carb block on training days

- **GIVEN** the goal Lose weight and last week's average 95.5 kg (1.5% more)
- **WHEN** the person opens Progress
- **THEN** the banner reads "Losing fast: more than 1% a week. Consider adding one carb block on
  training days."
- **AND WHEN** they go to yesterday, there is no banner; back on today it shows again
- **VERIFY** flow `.maestro/progress/advice-losing-fast.yaml`

#### Scenario: Two slow weeks suggest checking first, then a carb block less on rest days

- **GIVEN** the goal Lose weight, last week's average 94.3 kg and the week before's 94.5 kg (0.2%
  a week)
- **WHEN** the person opens Progress
- **THEN** the banner reads "Little or no weight loss for 2 weeks. Check your weigh-ins and steps
  first, then consider removing one carb block on rest days."
- **VERIFY** flow `.maestro/progress/advice-stalled.yaml`

#### Scenario: Low rest days are not lowered further

- **GIVEN** the same two slow weeks, and Rest day set to 1200 kcal in onboarding's calculator
- **WHEN** the person opens Progress
- **THEN** the banner reads "Little or no weight loss for 2 weeks. Check your weigh-ins and steps.
  Your rest days are already low, so keep your blocks as they are."
- **VERIFY** flow `.maestro/progress/advice-rest-days-low.yaml`

#### Scenario: Calories and macros names grams and kcal

- **GIVEN** the goal Lose weight, last week's average 95.5 kg, and Tracking set to Calories and
  macros with 30 g carb blocks
- **WHEN** the person opens Progress
- **THEN** the banner reads "Losing fast: more than 1% a week. Consider adding 30 g of carbs (about
  140 kcal) on training days."
- **VERIFY** flow `.maestro/progress/advice-macros.yaml`

### Requirement: No weight advice without grounds for it

Progress SHALL show no weight advice without a goal, for an earlier day, when a compared week has weigh-ins on
fewer than 4 days, or when no rule of the person's goal holds. At or past the goal weight, Lose weight SHALL show only
Losing fast, and Gain weight only Gaining faster than planned.

#### Scenario: Other goals get no advice meant for losing weight

- **GIVEN** the goal Gain weight and last week's average 95.5 kg (1.5% more), with no weigh-ins before that
- **WHEN** the person opens Progress
- **THEN** the weight and measurements cards show with no banner between them
- **VERIFY** flow `.maestro/progress/advice-other-goal.yaml`

#### Scenario: Too few weigh-ins give no advice

- **GIVEN** the goal Lose weight and only 3 weigh-ins last week, all 95.5 kg
- **WHEN** the person opens Progress
- **THEN** the weight and measurements cards show with no banner between them
- **VERIFY** flow `.maestro/progress/advice-few-weigh-ins.yaml`

#### Scenario: One slow week alone gives no advice

- **GIVEN** the goal Lose weight, last week's average 94.3 kg (0.2% more) and the week before's
  95.2 kg (0.9% a week)
- **WHEN** the person opens Progress
- **THEN** the weight and measurements cards show with no banner between them
- **VERIFY** flow `.maestro/progress/advice-one-slow-week.yaml`

#### Scenario: At the goal weight, no advice to eat less

- **GIVEN** the goal Lose weight, the two slow weeks (0.2% a week), and a goal weight above this
  week's 94.1 kg
- **WHEN** the person opens Progress
- **THEN** the weight and measurements cards show with no banner between them
- **VERIFY** flow `.maestro/progress/advice-goal-reached.yaml`

#### Scenario: At the goal weight, no advice to eat more

- **GIVEN** the goal Gain weight, two weeks of losing 0.2%, and a goal weight below this week's 94.1 kg
- **WHEN** the person opens Progress
- **THEN** the weight and measurements cards show with no banner between them
- **VERIFY** flow `.maestro/progress/advice-gain-goal-reached.yaml`

### Requirement: Adjust on the weight advice

When the weekly weight advice suggests a carb block more or less, its banner SHALL have "Adjust". It
SHALL open the block calculator on that day type with exactly the suggested blocks, and say where they
come from. Save SHALL return to Progress. Advice that suggests no change SHALL have no "Adjust".

#### Scenario: Adjust opens the calculator with the exact blocks

- **GIVEN** the goal Lose weight with 6 / 6 / 6 blocks on both day types and two slow weeks (0.2% a
  week, made-up weigh-ins)
- **WHEN** the person taps Adjust
- **THEN** the calculator shows "One carb block less on rest days", Rest day with 6 / 5 / 6 blocks and
  2000 kcal (which would be split into 5 / 6 / 6), and Training still at 6 / 6 / 6
- **VERIFY** flow `.maestro/progress/advice-adjust.yaml`

#### Scenario: Adjust in Calories and macros names grams

- **GIVEN** the goal Lose weight, 1.5% lost this week, and Tracking set to Calories and macros
- **WHEN** the person taps Adjust
- **THEN** the calculator shows "30 g of carbs more on training days" and Training at "210 g" carbs
- **VERIFY** flow `.maestro/progress/advice-adjust-macros.yaml`

### Requirement: No new advice right after a change

Until 14 days after Training or Rest last changed, Progress SHALL NOT suggest changing them, because
the weigh-ins still show the weight from before. On track SHALL still show. The first blocks a person
saves SHALL NOT count as a change.

#### Scenario: Saving the adjusted blocks removes the advice, and Undo brings it back

- **GIVEN** the calculator opened with Adjust, Rest day at 6 / 5 / 6
- **WHEN** the person taps Save
- **THEN** Progress shows "New blocks apply from today" and no advice
- **AND** after Undo the advice shows again
- **AND** saved once more, there is still no advice after closing and opening Peak, and My regimen
  shows Rest at "6 P", "5 C" and "6 F"
- **VERIFY** flow `.maestro/progress/advice-adjust.yaml`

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

With a body measurement up to the last day of Progress's period, or a progress photo on any day, Progress's
measurements card SHALL open Measurement history; with neither it SHALL NOT offer it. It shows waist, chest, arms or thighs, with the latest value, the change since the start of the period in its date bar (3M, 6M or All, All at first), the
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

#### Scenario: Only photos, no body measurements

- **GIVEN** Progress with a weigh-in today, no body measurements and no photos
- **THEN** the Measurements card reads "No measurements yet" with Add measurements, and has no Measurement history
- **AND WHEN** the person saves only a Front photo on yesterday, the card reads the same and has Measurement history too,
  also when the period ends before yesterday
- **AND WHEN** they tap it, yesterday has a row with the photo mark and no value
- **VERIFY** flow `.maestro/progress/history-photos-no-measurements.yaml`

#### Scenario: The last photo deleted

- **GIVEN** the photo above as the only one, and no body measurements
- **WHEN** the person opens it from Measurement history, deletes it and goes back to Progress
- **THEN** the Measurements card has no Measurement history
- **VERIFY** flow `.maestro/progress/history-photos-no-measurements.yaml`

### Requirement: Measurements and Photos tabs

Progress SHALL show Measurements and Photos as tabs across the width under its title, with a line under the
selected one. Tapping a tab or swiping sideways SHALL open the other page. A sideways drag that starts on the
weight chart SHALL read the chart and SHALL NOT change the tab. Each page SHALL keep its scroll position, and the
selected tab SHALL survive rotation and coming back from another screen.

#### Scenario: Tapping a tab opens its page

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today and no photos
- **WHEN** the person taps Photos
- **THEN** Photos is selected and Measurements isn't, "Progress photos" shows, and the date bar and New
  measurement are gone
- **AND WHEN** they tap Measurements, it is selected again with 94.1 kg, the date bar and New measurement
- **VERIFY** flow `.maestro/progress/tabs-tap.yaml`

#### Scenario: Swiping moves between the pages

- **GIVEN** Progress on Measurements with 94.1 kg
- **WHEN** the person swipes left on the page, starting outside the chart
- **THEN** Photos is selected and "Progress photos" shows
- **AND WHEN** they swipe left again, Photos stays
- **AND WHEN** they swipe right, Measurements is selected with 94.1 kg
- **VERIFY** flow `.maestro/progress/tabs-swipe.yaml`

#### Scenario: Dragging along the weight chart keeps the tab

- **GIVEN** Progress on Measurements with a weigh-in of 94.1 kg today
- **WHEN** the person drags left, then right, along the weight chart
- **THEN** the line above the chart reads "Today · 94.1 kg · average 94.1 kg", and Measurements stays selected
- **VERIFY** flow `.maestro/progress/tabs-chart-drag.yaml`

#### Scenario: The photo slider and Photos' angles don't fight with the swipe

- **GIVEN** two Front photos, and Compare open on Slider
- **WHEN** the person drags the slider left, then goes back
- **THEN** the slider moved, and Progress shows Photos with both photos
- **AND WHEN** they swipe right starting on Front, Side and Back, Measurements opens and the chosen angle stays
- **VERIFY** flow `.maestro/progress-photos/tabs-photo-slider.yaml`

#### Scenario: Home's weight card opens Measurements after Photos

- **GIVEN** Measurements scrolled down to its tiles, then Photos opened
- **WHEN** the person taps Home, then Home's weight card
- **THEN** Measurements is selected, at the top with "94.1 kg"
- **AND WHEN** they open Photos, tap Home and then Progress in the bottom bar, Photos is still selected
- **VERIFY** flow `.maestro/progress/tabs-home-weight-card.yaml`

#### Scenario: Each tab keeps its place

- **GIVEN** Measurements scrolled down to the Weight history button
- **WHEN** the person opens Photos and comes back, or opens Weight history and goes back
- **THEN** Measurements is still scrolled to that button
- **AND WHEN** they open Photos and turn the phone, Photos is still selected
- **VERIFY** flow `.maestro/progress/tabs-keep-place.yaml`

#### Scenario: TalkBack reads the tabs as tabs

- **GIVEN** TalkBack on, and Progress on Measurements
- **WHEN** the person moves to Measurements, then Photos
- **THEN** TalkBack says each is a tab, and that Measurements is selected
- **VERIFY** manual (Maestro has no TalkBack; the role and selected state are checked in the element tree)

### Requirement: Photos in New measurement

New measurement SHALL offer Add photos, with a place for a Front, a Side and a Back photo, each taken with the camera
or chosen from the gallery without a permission. Save SHALL put them on the sheet's day, also without any numbers, next
to photos the day already has, and Undo SHALL take them back with the numbers. Discarding the sheet SHALL leave no
photo and no file. The sheet SHALL come back with what was in it when Android ends Peak while it is open.

#### Scenario: One visit logs weight and photos for a day

- **GIVEN** Progress with a weigh-in today, no photos, and two made-up pictures in the gallery
- **WHEN** the person opens New measurement, picks yesterday, types weight "94.6", chooses a picture for Front and
  another for Side, and taps Save
- **THEN** "Measurement saved" shows with Undo
- **AND** Photos has one photo under Front and one under Side, both with yesterday's date
- **VERIFY** flow `.maestro/progress/sheet-photos-day.yaml`

#### Scenario: Only photos

- **GIVEN** Progress without photos, and New measurement open with no numbers, where Save is off
- **WHEN** the person takes a photo for Back with the camera
- **THEN** the place shows it and Save is on
- **AND WHEN** they tap Save, "Photo added" shows, and Photos has it under Back with today's date
- **VERIFY** flow `.maestro/progress/sheet-photos-only.yaml`

#### Scenario: Undo takes back the numbers and the photos

- **GIVEN** a weigh-in of 94.1 kg today and no photos
- **WHEN** the person saves weight "94.6" with a Front photo and taps Undo
- **THEN** the weight is 94.1 kg again and Photos has none
- **VERIFY** flow `.maestro/progress/sheet-photos-undo.yaml`

#### Scenario: Removing a photo, and Cancel

- **GIVEN** New measurement with a Front photo chosen and no numbers
- **WHEN** the person taps it and Remove
- **THEN** the place is empty and Save is off
- **AND WHEN** they choose it again and tap Cancel, "Discard changes?" shows, and Keep editing leaves the photo there
- **AND WHEN** they tap Cancel and Discard, Photos has none, and New measurement opens with empty places
- **VERIFY** flow `.maestro/progress/sheet-photos-cancel.yaml`

#### Scenario: A second photo of the same side on one day

- **GIVEN** a Front photo on yesterday
- **WHEN** the person saves another Front photo on yesterday from New measurement
- **THEN** Photos shows both under Front, each with yesterday's date
- **VERIFY** flow `.maestro/progress/sheet-photos-second.yaml`

#### Scenario: A picture that can't be read, in New measurement

- **GIVEN** a damaged picture file in the gallery
- **WHEN** the person picks it for Front in New measurement
- **THEN** "Couldn’t open that photo. Try another one." shows under the places, and Front stays empty
- **VERIFY** flow `.maestro/progress/sheet-photos-cancel.yaml`

#### Scenario: Android closes Peak while the camera or the gallery is open from New measurement

- **GIVEN** New measurement on yesterday with weight "94.6" and a Front photo, the camera or the gallery opened for
  Side, and Android then ending Peak to free memory
- **WHEN** the person accepts or picks a photo
- **THEN** Peak opens on New measurement with yesterday, "94.6" and both photos, and Save stores them all
- **VERIFY** manual (Maestro can't end the app in the background: `adb shell am kill`, steps in the report); the saved
  state is checked by `ProgressViewModelTest` and `ProgressPhotosViewModelTest`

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

### Requirement: Weekly weight advice for Maintain and Gain

With the goal Maintain weight, Progress's advice SHALL be On track within 0.25% a week, and a carb block more or less after
two weeks in a row of losing or gaining more. With Gain weight it SHALL be On track within a quarter of the person's pace,
a carb block more after two weeks under half of it, and one less after two weeks over both 0.5% and their pace. Lose
weight's floor, "Adjust" and 14-day wait SHALL apply.

#### Scenario: A steady weight is on track for Maintain

- **GIVEN** the goal Maintain weight, 94.1 kg this week and 94.3 kg last week (0.21% more; made-up weigh-ins imported from a
  file, as in every scenario here)
- **WHEN** the person opens Progress
- **THEN** the banner reads "On track: your weight is steady. Keep your blocks as they are."
- **VERIFY** flow `.maestro/progress/advice-maintain-steady.yaml`

#### Scenario: Two weeks of losing with Maintain suggest a carb block on training days

- **GIVEN** the goal Maintain weight at 2,730 kcal (7 / 8 / 8 blocks), 94.1 kg this week, 94.7 kg last week and 95.2 kg the week before
- **WHEN** the person opens Progress
- **THEN** the banner reads "Losing weight for 2 weeks. Consider adding one carb block on training days."
- **AND WHEN** they tap Adjust, the calculator shows "One carb block more on training days" and Training at 7 / 9 / 8
- **AND WHEN** they tap Save, Progress shows "New blocks apply from today" and no advice
- **VERIFY** flow `.maestro/progress/advice-maintain-losing.yaml`

#### Scenario: Two weeks of gaining with Maintain suggest a carb block less on rest days

- **GIVEN** the goal Maintain weight, 94.1 kg this week, 93.5 kg last week and 92.9 kg the week before
- **WHEN** the person opens Progress
- **THEN** the banner reads "Gaining weight for 2 weeks. Consider removing one carb block on rest days."
- **AND** in Calories and macros it reads "Gaining weight for 2 weeks. Consider removing 30 g of carbs (about 140 kcal) on
  rest days."
- **VERIFY** flow `.maestro/progress/advice-maintain-gaining.yaml`

#### Scenario: Gaining at the chosen pace is on track

- **GIVEN** the goal Gain weight at 0.25 kg a week, 94.1 kg this week and 93.8 kg last week
- **WHEN** the person opens Progress
- **THEN** the banner reads "On track: gaining at about your pace. Keep your blocks as they are."
- **VERIFY** flow `.maestro/progress/advice-gain-on-pace.yaml`

#### Scenario: Two weeks without a gain suggest a carb block on training days

- **GIVEN** the goal Gain weight at 0.25 kg a week, and two weeks of losing 0.2%
- **WHEN** the person opens Progress
- **THEN** the banner reads "Gaining less than planned for 2 weeks. Consider adding one carb block on training days."
- **VERIFY** flow `.maestro/progress/advice-gain-slow.yaml`

#### Scenario: Two weeks of gaining fast suggest a carb block less on rest days

- **GIVEN** the goal Gain weight at 0.25 kg a week at 3,000 kcal (8 / 9 / 9 blocks), 94.1 kg this week, 93.5 kg last week and 92.9 kg the
  week before (0.6% a week)
- **WHEN** the person opens Progress
- **THEN** the banner reads "Gaining faster than planned for 2 weeks. Consider removing one carb block on rest days."
- **AND WHEN** they tap Adjust, the calculator shows "One carb block less on rest days" and Rest day at 8 / 8 / 9
- **VERIFY** flow `.maestro/progress/advice-gain-fast.yaml`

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
