# nutrition Specification

## Purpose

What Peak stores for the block system (foods, logged food, saved meals, the week schedule
and each day's target) and how blocks are worked out from grams for display.

## Requirements

### Requirement: Logged food is stored as grams

Each logged entry SHALL store absolute protein, carb and fat grams and its kcal for its date,
whether it was logged from a food or as a quick add. A day's totals SHALL be the sum of its
entries' grams and kcal and SHALL update as entries are added or removed.

#### Scenario: Today's totals add up food and quick adds

- **GIVEN** today has 150 g of a food with 130 kcal, 20 g protein, 0 g carbs and 5 g fat per
  100 g, logged as 195 kcal, 30 g protein and 7.5 g fat, and a quick add of 0 g protein,
  60 g carbs, 0 g fat, logged as 276 kcal (60 × 4 plus the hidden share)
- **AND** yesterday has a quick add of 50 g protein
- **WHEN** today's totals are read
- **THEN** they are 471 kcal, 30 g protein, 60 g carbs and 7.5 g fat
- **AND** after the quick add is removed, the totals update to 195 kcal, 30 g, 0 g and 7.5 g
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`: no screen shows
  totals yet)

#### Scenario: A day with nothing logged totals zero

- **GIVEN** nothing is logged today
- **WHEN** today's totals are read
- **THEN** they are 0 kcal, 0 g protein, 0 g carbs and 0 g fat
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`)

### Requirement: Blocks are worked out from grams

Blocks SHALL be computed for display as grams divided by the current block size, and
SHALL NOT be stored. Changing block sizes SHALL NOT change any logged grams.

#### Scenario: Grams become blocks with the current block size

- **GIVEN** block sizes of 25 g protein, 30 g carbs and 10 g fat
- **WHEN** 50 g protein, 45 g carbs and 4 g fat are converted
- **THEN** they are 2 protein blocks, 1.5 carb blocks and 0.4 fat blocks
- **AND** with a protein block size of 0, no protein block value is given
- **VERIFY** manual (checked by the unit test `BlockCalculatorTest`)

#### Scenario: Changing block sizes keeps logged grams

- **GIVEN** 50 g protein logged today with a protein block size of 25 g (2 blocks)
- **WHEN** the protein block size is changed to 20 g
- **THEN** the entry still has 50 g protein, and shows as 2.5 blocks
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest` and the unit test
  `BlockCalculatorTest`)

### Requirement: Deleting a food keeps history

Deleting a food SHALL keep every entry logged from it, with its grams, and SHALL remove
the food from saved meals.

#### Scenario: A deleted food's entries keep their grams

- **GIVEN** a custom food "Skyr" logged today as 150 g (16.5 g protein), and a saved meal
  "Breakfast" with Skyr 150 g and a quick add of 30 g carbs
- **WHEN** Skyr is deleted
- **THEN** today's entry is still there with 16.5 g protein and no food
- **AND** "Breakfast" has only the 30 g carbs quick add
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`)

### Requirement: Saved meals

A saved meal SHALL have a name, an optional time or slot, the day types it's for (Training, Rest, both or
neither) and an ordered list of items, each either a food with its grams or a quick add of protein, carb
and fat grams. Each item SHALL keep the kcal and grams of protein, carbs and fat it was saved with, so a
later change of the food doesn't change the meal.

#### Scenario: A saved meal keeps its items in order

- **GIVEN** a saved meal "Post-workout" with oats 80 g, then a quick add of 25 g protein
- **WHEN** the meal is read back
- **THEN** it has the two items in that order with the same grams
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`)

#### Scenario: A food that changes later leaves its meals alone

- **GIVEN** a saved meal with 200 g of a food at 112 kcal per 100 g (224 kcal)
- **WHEN** the food's values become 150 kcal per 100 g, and the meal is renamed and saved
- **THEN** the meal still has 224 kcal
- **VERIFY** manual (checked by the unit test `SavedMealRepositoryImplTest`: Peak has no screen that
  changes a food)

#### Scenario: Updating from database version 12 keeps saved meals

- **GIVEN** a database at version 12 with a meal "Breakfast" of 150 g of a food at 60 kcal per 100 g
- **WHEN** the app opens it with database version 13
- **THEN** the meal is for both day types, has no slot, and its food has 90 kcal
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't install an older
  build mid-flow)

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

### Requirement: Blocks today

Nutrition today SHALL show one row each for protein, carbs and fat with the blocks eaten
today, the day's target, and "x to go", "Goal reached" or "x over goal". The rows SHALL
have −, +½ and +1 buttons that change today's blocks by half or one block, stored as grams.

#### Scenario: A day with nothing logged shows zero against the target

- **GIVEN** onboarding just finished with Training at 1700 kcal (4 / 5 / 5 blocks) and Rest
  at 1500 kcal (4 / 4 / 4), at 25 / 30 / 10 g per block, as every scenario here starts
  (helper `.maestro/_peak/start-on-nutrition.yaml`)
- **WHEN** the user opens the Nutrition tab
- **THEN** the chip shows "Training day"
- **AND** Protein shows "0 / 4" and "4 to go", Carbs "0 / 5" and "5 to go", Fat "0 / 5"
  and "5 to go"
- **AND** the estimate shows "0 / 1670 kcal · 0 g protein"
- **AND** Logged today shows "Nothing logged yet", and Quick log shows "Save meals you eat
  often and log them here in one tap."
- **AND** each row's − is disabled
- **VERIFY** flow `.maestro/nutrition/first-day.yaml`

#### Scenario: +1 and +½ add blocks and update the estimate

- **GIVEN** a Training day with nothing logged
- **WHEN** the user taps +1 on Protein and +½ on Carbs
- **THEN** Protein shows "1 / 4" and "3 to go", and Carbs "½ / 5" and "4½ to go"
- **AND** the estimate shows "184 / 1670 kcal · 25 g protein" (25 g protein and 15 g carbs,
  160 kcal plus the hidden share)
- **AND** Logged today shows one entry, "Added with buttons", with "1 P · ½ C"
- **VERIFY** flow `.maestro/nutrition/log-blocks.yaml`

#### Scenario: − takes back half a block, down to zero

- **GIVEN** a Training day where +1 was tapped on Protein
- **WHEN** the user taps − on Protein twice
- **THEN** after the first tap Protein shows "½ / 4" and "3½ to go"
- **AND** after the second it shows "0 / 4", its − is disabled, and Logged today shows
  "Nothing logged yet"
- **VERIFY** flow `.maestro/nutrition/minus.yaml`

#### Scenario: Reaching and passing the goal

- **GIVEN** a Training day with nothing logged
- **WHEN** the user taps +1 on Protein four times, then once more
- **THEN** after four taps Protein shows "4 / 4" and "Goal reached"
- **AND** after the fifth it shows "5 / 4" and "1 over goal", with the fifth pip striped in
  the protein colour, not red
- **VERIFY** flow `.maestro/nutrition/over-goal.yaml` (the pip's look from its screenshot,
  checked in the report)

### Requirement: Undo a log

Each −, +½ or +1 SHALL show a snackbar naming what changed, with Undo. Undo SHALL take back
that change only.

#### Scenario: Undo takes back the last tap

- **GIVEN** a Training day with nothing logged
- **WHEN** the user taps +1 on Protein, then Undo in the snackbar "Logged: +1 P"
- **THEN** Protein shows "0 / 4" and Logged today "Nothing logged yet"
- **AND** after +1, +1 and then − on Protein, the snackbar shows "Removed: ½ P", and Undo
  brings Protein back to "2 / 4"
- **VERIFY** flow `.maestro/nutrition/undo.yaml`

### Requirement: Today's log is kept per day

Today's blocks SHALL still be there after the app restarts, and a new day SHALL start at
zero blocks at local midnight, with earlier days' logs kept.

#### Scenario: A restart keeps today's blocks

- **GIVEN** a Training day with +1 Protein and +½ Fat logged
- **WHEN** the app is stopped and started again without clearing its data, and the user
  opens the Nutrition tab
- **THEN** Protein shows "1 / 4" and Fat "½ / 5"
- **VERIFY** flow `.maestro/nutrition/restart-keeps-blocks.yaml`

#### Scenario: A new day starts at zero

- **GIVEN** 2 protein blocks logged at 23:50
- **WHEN** the clock passes midnight while Nutrition today is open
- **THEN** Protein shows "0 / 4", and the previous date still has its 50 g protein
- **VERIFY** manual (checked by the unit test `NutritionTodayViewModelTest` with a fixed
  clock: Maestro can't move the emulator's date)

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
  "115 / 1430 kcal · 25 g protein"
- **AND** Protein still shows "1 / 4"
- **AND** tapping the chip and picking "Training day" shows "Training day" and Carbs "0 / 5"
- **VERIFY** flow `.maestro/nutrition/day-type-switch.yaml`

#### Scenario: Picking a custom day type for today

- **GIVEN** a day type "Refeed" with 4 / 8 / 2 blocks, on a Training day
- **WHEN** the user taps the day chip and picks "Refeed"
- **THEN** the chip shows "Refeed", and Carbs shows "0 / 8" and Fat "0 / 2"
- **VERIFY** flow `.maestro/nutrition/custom-day-type.yaml`

### Requirement: Home shows today's blocks

Home's Nutrition today card SHALL show today's day type and the blocks eaten against
today's target for each macro, and SHALL keep its "Log first meal" state until something
is logged today.

#### Scenario: Home's card follows what was logged

- **GIVEN** a Training day with nothing logged
- **WHEN** the user opens Home
- **THEN** the card shows "Training day" and "Log first meal"
- **AND** after +1 Protein and +½ Fat on Nutrition today and going back to Home, the card
  shows Protein "1 / 4", Carbs "0 / 5" and Fat "½ / 5"
- **VERIFY** flow `.maestro/nutrition/home-card.yaml`

### Requirement: Tracking choice

Profile's Tracking row SHALL open the Tracking dialog with Blocks and Calories and macros,
Blocks by default. OK SHALL save the selected option and show it on the row; Cancel and Back
SHALL close the dialog without saving. The choice SHALL be kept after the app restarts and
SHALL NOT change any logged grams.

#### Scenario: Blocks is the default, and Cancel keeps it

- **GIVEN** onboarding just finished (helper `.maestro/_peak/start-on-home.yaml`)
- **WHEN** the user opens Profile from Home's avatar and taps the Tracking row
- **THEN** the row showed "Blocks" before the tap
- **AND** the dialog "Tracking" shows Blocks ("Count P, C and F blocks. Best with a
  regimen.") selected and Calories and macros ("Grams and kcal, as most food trackers show them.") not
  selected, and "Your logs stay the same. Only how Peak shows them changes."
- **AND** after selecting Calories and macros and tapping Cancel, the row still shows
  "Blocks", and Nutrition today still shows "Blocks today"
- **VERIFY** flow `.maestro/nutrition/tracking-dialog.yaml`

#### Scenario: Choosing Calories and macros is kept after a restart

- **GIVEN** onboarding just finished, with Tracking on Blocks
- **WHEN** the user picks Calories and macros in the Tracking dialog and taps OK
- **THEN** the row shows "Calories and macros", and Nutrition today shows "Macros today"
- **AND** after the app is stopped and started again without clearing its data, the row
  still shows "Calories and macros" and Nutrition today "Macros today"
- **VERIFY** flow `.maestro/nutrition/tracking-switch.yaml`

### Requirement: Macros today

In Calories and macros, Nutrition today SHALL show a "Macros today" section led by the day's
kcal, eaten against target with the kcal to go, then one row per macro with grams eaten
against the target grams (blocks × block size) and "x g to go", "Goal reached" or "x g over
goal". The day's kcal SHALL be the one Blocks shows; the kcal target SHALL be the day type's
saved kcal, else the blocks' kcal. Blocks SHALL NOT be shown.

#### Scenario: A day with nothing logged shows grams and kcal

- **GIVEN** onboarding just finished with Training 4 / 5 / 5 blocks at 25 / 30 / 10 g per
  block (helper `.maestro/_peak/start-on-nutrition.yaml`), and Tracking set to Calories and
  macros (helper `.maestro/_peak/use-macros.yaml`)
- **WHEN** the user opens the Nutrition tab
- **THEN** the chip shows "Training day" and the section "Macros today" shows
  "0 / 1700 kcal" and "1700 kcal to go" (the 1700 kcal the helper saved Training
  with; Blocks shows 1670, the blocks' kcal)
- **AND** Protein shows "0 / 100 g" and "100 g to go", Carbs "0 / 150 g" and "150 g to go",
  Fat "0 / 50 g" and "50 g to go"
- **AND** no "1 block = …" line and no "/ 4"-style block count shows
- **VERIFY** flow `.maestro/nutrition/macros-first-day.yaml`

#### Scenario: Passing the goal in grams

- **GIVEN** a Training day in Calories and macros with nothing logged
- **WHEN** the user taps the largest + on Protein (one block, "+25 g") four times, then once more
- **THEN** after four taps Protein shows "100 / 100 g" and "Goal reached"
- **AND** after the fifth it shows "125 / 100 g" and "25 g over goal", with the bar's extra
  striped in the protein colour, not red
- **VERIFY** flow `.maestro/nutrition/macros-over-goal.yaml` (the bar's look from its
  screenshot, checked in the report)

#### Scenario: The goal's kcal is the target in Calories and macros, the blocks' in Blocks

- **GIVEN** onboarding finished with the sample person (Male, 25, 186 cm, 94.1 kg, On my
  feet) and Lose weight on Standard, so Training was saved with 2180 kcal and 6 / 6 / 6
  blocks
- **WHEN** the user opens Nutrition on a Training day in Blocks, then switches Tracking to
  Calories and macros
- **THEN** Blocks shows "0 / 2140 kcal" (the blocks' kcal)
- **AND** Macros today shows "0 / 2180 kcal" and "2180 kcal to go"
- **AND** after raising Training's protein to 7 blocks in My regimen, Macros today shows
  "0 / 2250 kcal" (blocks set by hand: the blocks' kcal)
- **VERIFY** flow `.maestro/nutrition/macros-goal-target.yaml`

### Requirement: Quick log in grams

In Calories and macros, each macro row SHALL keep three buttons that remove half a block and
add half or one block of that macro, labelled in grams of the block size, with the same
snackbar and Undo as in Blocks, in grams. Switching to Blocks SHALL show the same log in
blocks.

#### Scenario: The buttons add grams, and Blocks shows the same log

- **GIVEN** a Training day in Calories and macros with nothing logged, at 25 / 30 / 10 g per
  block
- **WHEN** the user taps "+25 g" on Protein and "+15 g" on Carbs
- **THEN** Protein shows "25 / 100 g" and "75 g to go", and Carbs "15 / 150 g" and
  "135 g to go"
- **AND** the kcal line shows "184 / 1700 kcal" and "1516 kcal to go"
- **AND** the snackbar said "Logged: +15 g carbs", and Logged today shows "Added with
  buttons" with "25 g P · 15 g C"
- **AND** after switching Tracking to Blocks, Protein shows "1 / 4" and Carbs "½ / 5"
- **VERIFY** flow `.maestro/nutrition/macros-log.yaml`

### Requirement: Home shows today's grams

In Calories and macros, Home's Nutrition today card SHALL show grams eaten against the target
grams for each macro and the day's kcal against the target Macros today shows, and SHALL keep its "Log first
meal" state until something is logged today.

#### Scenario: Home's card in grams follows what was logged

- **GIVEN** a Training day in Calories and macros with nothing logged
- **WHEN** the user opens Home
- **THEN** the card shows "Training day" and "Log first meal"
- **AND** after "+25 g" on Protein and "+5 g" on Fat on Nutrition today and going back to
  Home, the card shows Protein "25 / 100 g", Carbs "0 / 150 g", Fat "5 / 50 g" and
  "167 / 1700 kcal"
- **VERIFY** flow `.maestro/nutrition/home-card-macros.yaml`

### Requirement: Logged today lists foods

Logged today SHALL list each food added today on its own row, ordered by time with the
"Added with buttons" row, showing the food's name, grams, time and its blocks or grams by
the Tracking choice. Each food row SHALL have a Remove icon button that removes the entry and
offers Undo in the snackbar.

#### Scenario: A food row can be removed and brought back

- **GIVEN** a Training day in Blocks with 222 g of "Chicken, breast, boneless, skinless, raw"
  added (Protein "2 / 4", "249 / 1670 kcal")
- **WHEN** the user taps the Remove icon button on its row in Logged today
- **THEN** the row is gone, Protein shows "0 / 4", the kcal line "0 / 1670 kcal", and the
  snackbar says "Removed: Chicken, breast, boneless, skinless, raw"
- **AND** Undo brings the row back with "222 g", Protein "2 / 4" and "249 / 1670 kcal"
- **VERIFY** flow `.maestro/food/remove-food.yaml`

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

Tapping Nutrition's date SHALL open the shared month calendar without period chips, with days that have
anything logged (foods or the buttons' blocks) as filled circles, past days without as empty
circles, and future days greyed out and not pickable. Picking a day SHALL show it.

#### Scenario: The calendar marks logged days and picks a day

- **GIVEN** a Training day with +1 Protein logged today and nothing logged yesterday
- **WHEN** the person taps the date
- **THEN** the calendar shows no period chips, today chosen, yesterday not marked logged,
  tomorrow (when in this month) disabled, and ▶ to next month disabled
- **AND WHEN** they tap yesterday, the calendar closes and the date reads "Yesterday"
- **AND WHEN** they tap +1 on Protein and open the calendar again, yesterday is marked logged
- **VERIFY** flow `.maestro/nutrition/date-calendar.yaml`

### Requirement: Soft macro buttons

Each macro's +½ button on Nutrition SHALL use the macro's soft tint with its text colour (a
faint tint in dark theme), +1 SHALL keep the solid macro colour, and the last meal chip SHALL be
a neutral pill.

#### Scenario: +½ is a soft tint and +1 solid, in light and dark

- **GIVEN** a Training day in Blocks, and again in Calories and macros
- **WHEN** Nutrition is shown in light theme and in dark theme
- **THEN** each +½ (or "+15 g") button is its macro's soft tint with the macro's text colour,
  faint in dark theme rather than a solid green, blue or brown block, and each +1 is the solid
  macro colour
- **AND** tapping +½ on Carbs still shows "½ / 5"
- **VERIFY** manual (colour from the previews in light and dark and from the device's screenshot
  `log-blocks-rows` of `.maestro/nutrition/log-blocks.yaml`, which checks the count); contrast
  by `DataColorsTest`

#### Scenario: The last meal chip is a neutral pill

- **GIVEN** a last meal time of 19:00 saved in My regimen
- **WHEN** Nutrition shows today
- **THEN** the chip "Last meal by 19:00" is fully rounded, on a neutral surface with muted text
- **VERIFY** manual (shape from the previews and the device's screenshot of
  `.maestro/regimen/eating-window.yaml`)

### Requirement: Saved meals screen

Nutrition's Quick log card SHALL open Saved meals with "All meals". The screen SHALL list the saved meals
by name, each with its slot, day types, kcal, foods with grams, and its blocks (grams in Calories and
macros), and SHALL filter them by day type with the chips All, Training day and Rest day. Without meals
it SHALL offer to create the first one.

#### Scenario: No saved meals yet

- **GIVEN** a Training day in Blocks with nothing logged and no saved meals
- **WHEN** the user taps All meals on Nutrition's Quick log card
- **THEN** Saved meals shows "No saved meals yet" and "Create first meal", without chips
- **AND** "Create first meal" opens the editor "New meal" with Save off
- **VERIFY** flow `.maestro/nutrition/meals-empty.yaml`

#### Scenario: The chips filter by day type

- **GIVEN** the meals "Chicken lunch" for both day types and "Banana" for Training only
- **WHEN** the user taps Rest day, then Training day
- **THEN** Rest day shows only "Chicken lunch", and Training day shows both
- **VERIFY** flow `.maestro/nutrition/meals-filter.yaml`

#### Scenario: Calories and macros shows grams

- **GIVEN** the meal "Chicken lunch" of 200 g chicken breast and 100 g banana, and Tracking set to
  Calories and macros
- **WHEN** the user opens Saved meals and logs it
- **THEN** its card shows "321 kcal" and "46 g P", "23 g C", "4 g F", and no block sizes
- **AND** Nutrition shows "Logged: Chicken lunch · 321 kcal"
- **VERIFY** flow `.maestro/nutrition/meals-macros.yaml`

### Requirement: Meal editor

"New meal" and a tap on a meal's card SHALL open a sheet with the meal's name, slot, day types, foods
with grams, and the whole meal's total. It SHALL save only a meal with a name and at least one food, and
SHALL ask before deleting one.

#### Scenario: Creating a meal

- **GIVEN** no saved meals, at 25 / 30 / 10 g per block
- **WHEN** the user creates "Chicken lunch", when "Lunch", adds 200 g of chicken breast (USDA, 112 kcal,
  22.5 g protein and 1.93 g fat per 100 g) and 100 g of banana (97 kcal, 0.74 / 23 / 0.29 g), and saves
- **THEN** the card shows "Lunch · both day types · 321 kcal", both foods with their grams, and "1.8 P",
  "0.8 C", "0.4 F"
- **AND** the meal is still there after the app is closed and opened again
- **AND** nothing was logged
- **VERIFY** flow `.maestro/nutrition/meals-create.yaml`

#### Scenario: Changing and deleting a meal

- **GIVEN** the meal "Chicken lunch" of 200 g chicken breast and 100 g banana, logged once today
- **WHEN** the user opens it, changes the chicken to 100 g, removes the banana and saves
- **THEN** its card shows "112 kcal" and "0.9 P"
- **AND** after Delete and its confirmation the meal is gone, and today still has 321 kcal
- **VERIFY** flow `.maestro/nutrition/meals-edit-delete.yaml`

### Requirement: Logging a saved meal

Log SHALL add each of the meal's foods to the food log of the day Nutrition shows, with the grams, kcal
and macros the meal keeps, and SHALL return to Nutrition with a snackbar whose Undo removes exactly the
entries it added.

#### Scenario: Log and Undo

- **GIVEN** a Training day with 1 P added with the buttons, 222 g of chicken breast logged, and the meal
  "Chicken lunch" of 200 g chicken breast and 100 g banana
- **WHEN** the user taps Log on it
- **THEN** Nutrition shows "Logged: Chicken lunch · 1.8 P · 0.8 C · 0.4 F", 685 kcal eaten, and the
  chicken and banana as two more rows in Logged today
- **AND** Undo brings back 364 kcal, with the buttons' entry and the 222 g of chicken still there
- **VERIFY** flow `.maestro/nutrition/meals-log-undo.yaml`

#### Scenario: Logging on a past day

- **GIVEN** the meal "Chicken lunch", and Nutrition on yesterday
- **WHEN** the user opens All meals and taps Log
- **THEN** Saved meals says "Logs to" with yesterday's date, and Nutrition returns to yesterday with
  321 kcal
- **AND** today has 0 kcal
- **VERIFY** flow `.maestro/nutrition/meals-past-day.yaml`

### Requirement: Quick log's meals

Nutrition's Quick log card SHALL show the saved meals for the shown day's type (all of them on a custom
day type) with their blocks, or grams in Calories and macros. A tap SHALL log the meal to the day on
screen, with Undo.

#### Scenario: One tap logs a meal

- **GIVEN** a Training day in Blocks with nothing logged, and the meal "Chicken lunch" of 200 g chicken
  breast and 100 g banana
- **WHEN** the user taps "Chicken lunch" on the Quick log card, which shows "1.8 P · 0.8 C · 0.4 F"
- **THEN** Nutrition shows "Logged: Chicken lunch · 1.8 P · 0.8 C · 0.4 F" and 321 kcal eaten
- **AND** Undo brings back 0 kcal
- **VERIFY** flow `.maestro/nutrition/quicklog-meal.yaml`

#### Scenario: Only the day's meals show

- **GIVEN** a Training day, and the one saved meal "Chicken lunch" for Rest days only
- **WHEN** the user opens Nutrition, then switches today to Rest day
- **THEN** Quick log first says "No meals for this day type.", then shows "Chicken lunch"
- **VERIFY** flow `.maestro/nutrition/quicklog-day-type.yaml`

#### Scenario: A meal logged on a past day stays there

- **GIVEN** the meal "Chicken lunch", and Nutrition on yesterday
- **WHEN** the user taps it on the Quick log card
- **THEN** yesterday has 321 kcal, and today 0 kcal
- **VERIFY** flow `.maestro/nutrition/quicklog-past-day.yaml`
