# nutrition

## ADDED Requirements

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
