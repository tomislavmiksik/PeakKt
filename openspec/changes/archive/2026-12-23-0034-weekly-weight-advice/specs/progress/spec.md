## ADDED Requirements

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

Progress SHALL show no weight advice for other goals, for an earlier day, when a compared week has
weigh-ins on fewer than 4 days, or when neither rule holds; at or below the goal weight only
Losing fast SHALL show.

#### Scenario: Other goals get no advice meant for losing weight

- **GIVEN** the goal Gain weight and last week's average 95.5 kg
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
