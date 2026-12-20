# Spec delta: onboarding

## MODIFIED Requirements

### Requirement: Calculator starts from the goal

Step 4 of 4, the block calculator, SHALL show a "From your goal" row with the goal, pace and
kcal, and a Change link back to Your goal. The calories of both day types SHALL start at the
goal's kcal, with the blocks suggested from it as today. Save and start SHALL store the
About you answers, the goal and pace, and the goal's kcal on the profile, with the blocks.

#### Scenario: The calculator starts at the goal's kcal, and Change goes back

- **GIVEN** Your goal for the sample person, Lose weight on Standard
- **WHEN** the person taps Continue
- **THEN** the calculator shows "Step 4 of 4", the row "From your goal" with "Lose weight ·
  Standard · ~2,180 kcal", calories "2180", and 6 protein (150 g), 6 carb (180 g) and 6 fat
  (60 g) blocks
- **AND** the Rest day tab also shows "2180" and 6, 6 and 6 blocks
- **AND** Change opens Your goal with Lose weight still picked; picking Maintain and Continue
  shows "Maintain · ~2,730 kcal", calories "2730" and 7, 8 and 8 blocks
- **VERIFY** flow `.maestro/onboarding/calculator-from-goal.yaml`

#### Scenario: Save and start keeps the profile, and Nutrition counts down from the goal

- **GIVEN** the calculator for the sample person, Lose weight on Standard
- **WHEN** the person taps Save and start, sets Tracking to Calories and macros and opens
  Nutrition on a Training day
- **THEN** "Macros today" shows "0 / 2180 kcal" and "2180 kcal to go"
- **AND** Profile's header card shows "186 cm · 94.1 kg", and Edit profile shows Male and
  birth year (this year − 25)
- **AND** after the app restarts, the same holds
- **VERIFY** flow `.maestro/onboarding/save-from-goal.yaml`
