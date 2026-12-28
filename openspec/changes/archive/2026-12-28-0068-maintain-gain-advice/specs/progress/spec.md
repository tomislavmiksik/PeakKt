## ADDED Requirements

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

## MODIFIED Requirements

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
