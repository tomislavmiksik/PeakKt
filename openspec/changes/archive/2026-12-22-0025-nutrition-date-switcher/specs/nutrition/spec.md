# Spec delta: nutrition

## ADDED Requirements

### Requirement: Nutrition for a chosen day

Nutrition SHALL show the shared date switcher under its title, and SHALL show and log for the
chosen day: its day type, blocks or grams, kcal, logged list and the −, +½ and +1 buttons. On a
past day the titles SHALL drop "today". Days after today SHALL NOT be choosable.

#### Scenario: Stepping back shows the earlier day, and today keeps its log

- **GIVEN** a Training day with +1 Protein logged today and nothing logged yesterday (helper
  `.maestro/_peak/start-on-nutrition.yaml`)
- **WHEN** the person taps ◀ in the date switcher
- **THEN** the date reads "Yesterday" and ▶ is enabled
- **AND** Protein shows "0 / 4" (Protein is 4 blocks on Training and Rest alike), the card title is "Blocks", and the logged card
  is titled "Logged" with "Nothing logged yet"
- **AND WHEN** they tap ▶, the date reads "Today", ▶ is disabled, Protein shows "1 / 4" and the
  card title is "Blocks today"
- **VERIFY** flow `.maestro/nutrition/date-past-day.yaml`

#### Scenario: Blocks logged on a past day stay on that day

- **GIVEN** a Training day with nothing logged, Nutrition on yesterday
- **WHEN** the person taps +1 on Protein
- **THEN** the snackbar reads "Logged: +1 P", Protein shows "1 / 4", and the
  logged card shows "Added with buttons" with "1 P"
- **AND WHEN** they go to today, Protein shows "0 / 4" and Home's card shows Protein "0 / 4"
- **VERIFY** flow `.maestro/nutrition/date-log-past-day.yaml`

#### Scenario: A past day's day type changes that day only

- **GIVEN** a Training day, Nutrition on yesterday
- **WHEN** the person taps the day chip, sees the sheet titled "This day is…", and picks Rest
  day
- **THEN** the chip reads "Rest day"
- **AND WHEN** they go to today, the chip still reads "Training day"
- **VERIFY** flow `.maestro/nutrition/date-log-past-day.yaml`

#### Scenario: A chosen past day stays when the day turns

- **GIVEN** Nutrition on today at 23:50, and another time on yesterday at 23:50
- **WHEN** the clock passes midnight
- **THEN** the first moves to the new today, and the second stays on the day it showed
- **VERIFY** manual (checked by the unit test `NutritionTodayViewModelTest` with a fixed clock:
  Maestro can't move the emulator's date)

### Requirement: Calendar of days with food logged

Tapping Nutrition's date SHALL open the shared month calendar in Day mode, with days that have
anything logged (foods or the buttons' blocks) as filled circles, past days without as empty
circles, and future days greyed out and not pickable. Picking a day SHALL show it.

#### Scenario: The calendar marks logged days and picks a day

- **GIVEN** a Training day with +1 Protein logged today and nothing logged yesterday
- **WHEN** the person taps the date
- **THEN** the calendar shows no Day | Range switch, today chosen, yesterday not marked logged,
  tomorrow (when in this month) disabled, and ▶ to next month disabled
- **AND WHEN** they tap yesterday, the calendar closes and the date reads "Yesterday"
- **AND WHEN** they tap +1 on Protein and open the calendar again, yesterday is marked logged
- **VERIFY** flow `.maestro/nutrition/date-calendar.yaml`

## MODIFIED Requirements

### Requirement: Each day keeps its target

A day's target (day type, P/C/F blocks and grams per block) SHALL be stored per date. A
past date's target SHALL NOT change when the regimen changes; today's target SHALL follow
a regimen saved today. A past day without a stored target SHALL show the target the week's plan
gives it, and SHALL store it only when something is logged on it or its day type is switched.

#### Scenario: A regimen change keeps yesterday's target and updates today's

- **GIVEN** yesterday's and today's targets are Training, 7 / 5 / 2 blocks at 25 / 30 / 10 g
- **WHEN** the regimen is saved with Training at 8 / 6 / 2 blocks and a 20 g protein block
- **THEN** yesterday's target is still 7 / 5 / 2 blocks at 25 / 30 / 10 g
- **AND** today's target is 8 / 6 / 2 blocks at 20 / 30 / 10 g
- **VERIFY** manual (checked by the unit test `RegimenRepositoryImplTest` and the
  instrumented test `NutritionDaoTest`)

#### Scenario: Looking at a past day stores nothing until something is logged

- **GIVEN** a regimen with Training at 4 / 5 / 5 blocks and no target stored for last Monday
- **WHEN** Nutrition shows last Monday
- **THEN** it shows Training's 4 / 5 / 5 blocks, and still no target is stored for that date
- **AND WHEN** +1 Protein is logged there, the date's Training target is stored with the
  current block sizes
- **VERIFY** manual (checked by the unit test `NutritionRepositoryImplTest`; the screen side by
  the flow `.maestro/nutrition/date-log-past-day.yaml`)
