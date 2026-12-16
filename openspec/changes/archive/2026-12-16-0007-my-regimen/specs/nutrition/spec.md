# Spec delta: nutrition

## MODIFIED Requirements

### Requirement: Week schedule

Each weekday SHALL have at most one day type. A weekday without one SHALL be unscheduled,
and deleting a day type SHALL move its weekdays to Rest.

#### Scenario: Weekdays map to day types

- **GIVEN** Monday and Thursday set to Training and Sunday to Rest
- **WHEN** the schedule is read
- **THEN** Monday and Thursday are Training, Sunday is Rest, and the other four days are
  unscheduled
- **AND** after setting Monday to Rest, Monday is Rest
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`)

#### Scenario: Deleting a day type moves its weekdays to Rest

- **GIVEN** Saturday and Sunday scheduled as a custom day type "Refeed", and Monday as Training
- **WHEN** Refeed is deleted
- **THEN** Saturday and Sunday are Rest, and Monday is still Training
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`; the screen side by the
  flow `.maestro/regimen/delete-day-type.yaml`)

### Requirement: Today's day type follows the week's plan

A day SHALL be Training while the week has more planned trainings up to and including that
day than days already done as Training, so a missed training moves to the next day; a past day
not opened counts as missed. Otherwise it SHALL be its scheduled custom day type, or Rest.
Nothing SHALL carry into the next week. Without a saved schedule the plan SHALL alternate
Training and Rest from Monday.

#### Scenario: Planned trainings first, then rest for the rest of the week

- **GIVEN** a schedule with Monday and Tuesday Training and no other training
- **WHEN** each day of the week is opened in turn, with nothing switched
- **THEN** Monday and Tuesday are Training, and Wednesday to Sunday are Rest
- **VERIFY** manual (checked by the unit test `DayTypePlannerTest`: Maestro can't move the
  emulator's date)

#### Scenario: A missed training moves to the next day

- **GIVEN** a schedule with Monday, Wednesday and Friday Training
- **WHEN** Monday is switched to Rest on its chip
- **THEN** Tuesday is Training, Wednesday Training, Thursday Rest, Friday Training, and
  Saturday and Sunday Rest
- **VERIFY** manual (checked by the unit test `DayTypePlannerTest`)

#### Scenario: A missed training doesn't carry into the next week

- **GIVEN** a schedule with Monday, Wednesday and Friday Training, where Friday, Saturday and
  Sunday were all switched to Rest
- **WHEN** the next Monday and Tuesday are opened
- **THEN** Monday is Training and Tuesday is Rest
- **VERIFY** manual (checked by the unit test `DayTypePlannerTest`)

#### Scenario: A day the app wasn't opened on counts as missed

- **GIVEN** a schedule with Monday, Wednesday and Friday Training, and the app not opened on
  Monday
- **WHEN** the app is opened on Tuesday
- **THEN** Tuesday is Training
- **VERIFY** manual (checked by the unit test `DayTypePlannerTest`)

#### Scenario: Days before the app was first used don't count

- **GIVEN** a schedule with Monday, Wednesday and Friday Training, and the app installed and
  first opened on Friday
- **WHEN** the user opens Nutrition today that Friday
- **THEN** the chip shows "Training day" and no moved-training notice shows
- **AND** installed on a Tuesday with no schedule, the chip shows "Rest day"
- **VERIFY** manual (checked by the unit tests `DayTypePlannerTest` and
  `NutritionRepositoryImplTest`: Maestro can't pick the install's weekday)

#### Scenario: A moved training is explained on Nutrition today

- **GIVEN** a schedule with Monday, Wednesday and Friday Training, and Monday missed
- **WHEN** the user opens Nutrition today on Tuesday
- **THEN** the chip shows "Training day" and a notice under it says "Monday's training moved
  to today"
- **AND** after the chip is switched to "Rest day", the notice is gone
- **VERIFY** manual (checked by the unit test `NutritionTodayViewModelTest` with a fixed
  clock and a seeded week: Maestro can't move the emulator's date; the notice's look from a
  preview in the report)

#### Scenario: Without a schedule, days alternate from Monday

- **GIVEN** no saved schedule and nothing switched
- **WHEN** each day of the week is opened in turn
- **THEN** Monday, Wednesday, Friday and Sunday are Training, and Tuesday, Thursday and
  Saturday are Rest
- **VERIFY** manual (checked by the unit test `DayTypePlannerTest`)

#### Scenario: A weekday scheduled with a custom type is that type

- **GIVEN** a schedule with Monday and Wednesday Training, Saturday "Refeed" and the rest Rest
- **WHEN** each day of the week is opened in turn, with nothing switched
- **THEN** Saturday is Refeed
- **AND** with Wednesday missed, Thursday is Training and Saturday is still Refeed
- **AND** with Monday and Wednesday both missed and Thursday and Friday done as Rest, Saturday
  is Training
- **VERIFY** manual (checked by the unit test `DayTypePlannerTest`)

### Requirement: Switching today's day type

The day chip SHALL show today's day type, and today's targets SHALL be that day type's.
Tapping the chip SHALL open a "Today is…" sheet that lists every day type and an "Edit my
regimen" row. Picking a type SHALL switch today to it, keeping the logs.

#### Scenario: The chip switches today to Rest and back

- **GIVEN** a Training day with +1 Protein logged
- **WHEN** the user taps the "Training day" chip and picks "Rest day"
- **THEN** it shows "Rest day", Carbs shows "0 / 4", Fat "0 / 4", and the estimate
  "~120 / 1430 kcal · 25 g protein"
- **AND** Protein still shows "1 / 4"
- **AND** tapping the chip and picking "Training day" shows "Training day" and Carbs "0 / 5"
- **VERIFY** flow `.maestro/nutrition/day-type-switch.yaml`

#### Scenario: Picking a custom day type for today

- **GIVEN** a day type "Refeed" with 4 / 8 / 2 blocks, on a Training day
- **WHEN** the user taps the day chip and picks "Refeed"
- **THEN** the chip shows "Refeed", and Carbs shows "0 / 8" and Fat "0 / 2"
- **VERIFY** flow `.maestro/nutrition/custom-day-type.yaml`
