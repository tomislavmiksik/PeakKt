# Spec delta: nutrition

## Purpose

What Peak stores for the block system (foods, logged food, saved meals, the week schedule
and each day's target) and how blocks are worked out from grams for display.

## ADDED Requirements

### Requirement: Logged food is stored as grams

Each logged entry SHALL store absolute protein, carb and fat grams for its date, whether
it was logged from a food or as a quick add. A day's totals SHALL be the sum of its
entries' grams and SHALL update as entries are added or removed.

#### Scenario: Today's totals add up food and quick adds

- **GIVEN** today has 150 g of a food with 20 g protein, 0 g carbs and 5 g fat per 100 g,
  logged as 30 g protein and 7.5 g fat, and a quick add of 0 g protein, 60 g carbs, 0 g fat
- **AND** yesterday has a quick add of 50 g protein
- **WHEN** today's totals are read
- **THEN** they are 30 g protein, 60 g carbs and 7.5 g fat
- **AND** after the quick add is removed, the totals update to 30 g, 0 g and 7.5 g
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`: no screen shows
  totals yet)

#### Scenario: A day with nothing logged totals zero

- **GIVEN** nothing is logged today
- **WHEN** today's totals are read
- **THEN** they are 0 g protein, 0 g carbs and 0 g fat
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

A saved meal SHALL have a name and an ordered list of items, each either a food with its
grams or a quick add of protein, carb and fat grams.

#### Scenario: A saved meal keeps its items in order

- **GIVEN** a saved meal "Post-workout" with oats 80 g, then a quick add of 25 g protein
- **WHEN** the meal is read back
- **THEN** it has the two items in that order with the same grams
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`)

### Requirement: Week schedule

Each weekday SHALL have at most one day type. A weekday without one SHALL be unscheduled,
and deleting a day type SHALL unschedule its weekdays.

#### Scenario: Weekdays map to day types

- **GIVEN** Monday and Thursday set to Training and Sunday to Rest
- **WHEN** the schedule is read
- **THEN** Monday and Thursday are Training, Sunday is Rest, and the other four days are
  unscheduled
- **AND** after setting Monday to Rest, Monday is Rest
- **VERIFY** manual (checked by the instrumented test `NutritionDaoTest`)

### Requirement: Each day keeps its target

A day's target (day type, P/C/F blocks and grams per block) SHALL be stored per date. A
past date's target SHALL NOT change when the regimen changes; today's target SHALL follow
a regimen saved today.

#### Scenario: A regimen change keeps yesterday's target and updates today's

- **GIVEN** yesterday's and today's targets are Training, 7 / 5 / 2 blocks at 25 / 30 / 10 g
- **WHEN** the regimen is saved with Training at 8 / 6 / 2 blocks and a 20 g protein block
- **THEN** yesterday's target is still 7 / 5 / 2 blocks at 25 / 30 / 10 g
- **AND** today's target is 8 / 6 / 2 blocks at 20 / 30 / 10 g
- **VERIFY** manual (checked by the unit test `RegimenRepositoryImplTest` and the
  instrumented test `NutritionDaoTest`)
