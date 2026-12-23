## ADDED Requirements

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
