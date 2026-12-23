## ADDED Requirements

### Requirement: Recalculating from the goal

Profile's Nutrition card SHALL have "Recalculate from my goal". It SHALL open About you with the saved
answers and the latest weight, then Your goal, then the block calculator at the goal's calories for
Training and Rest. Nothing SHALL be stored before Save, which stores the answers, the goal, a typed
weight as today's weigh-in, and the blocks from today, and returns to Profile with Undo.

#### Scenario: Recalculate goes through the steps and saves the goal and the blocks

- **GIVEN** the sample person (25 years, 186 cm, 94.1 kg) with Maintain, 2730 kcal and 7 / 8 / 8 blocks
- **WHEN** they tap Recalculate from my goal
- **THEN** About you shows 25, 186 and 94.1, without "Step 2 of 4"
- **AND WHEN** they type 92 kg, pick Lose weight at 0.5 kg and go on
- **THEN** the calculator shows "Lose weight · 0.5 kg a week · ~2,150 kcal" and 2150 kcal
- **AND** after Save, Profile shows "~2,150 kcal" and "New blocks apply from today"
- **AND** My regimen shows 6 / 6 / 6 blocks for Training and Rest, also after a restart
- **VERIFY** flow `.maestro/profile/recalculate.yaml`

#### Scenario: Undo puts back the blocks and the goal, and keeps the weigh-in

- **GIVEN** the recalculation above, just saved
- **WHEN** the person taps Undo
- **THEN** Goal and pace shows "~2,730 kcal" and My regimen 7 / 8 / 8 blocks
- **AND** Profile's summary still shows 92.0 kg
- **VERIFY** flow `.maestro/profile/recalculate.yaml`

#### Scenario: Going back out of Recalculate changes nothing

- **GIVEN** Lose weight at 2180 kcal with 6 / 6 / 6 blocks, and the calculator reached with 80 kg and
  Gain weight
- **WHEN** the person taps Change, then the back arrow, then Back
- **THEN** each step shows what was typed, and Profile shows "~2,180 kcal" and 94.1 kg as before
- **AND** the blocks are still 6 / 6 / 6
- **VERIFY** flow `.maestro/profile/recalculate-back.yaml`

### Requirement: Goal and pace

Profile's Goals card SHALL show the goal, its pace and its daily calories, or "Not set". Tapping the
row SHALL open Your goal, whose Save stores only the goal; without a goal, About you SHALL come first.
When Training's or Rest's blocks don't fit the new calories, Profile SHALL offer blocks that do, next to
the current ones, and SHALL change them only on "Update blocks".

#### Scenario: A new pace offers blocks that fit it, and Update saves them

- **GIVEN** Lose weight at 0.5 kg a week, "~2,180 kcal", with 6 / 6 / 6 blocks
- **WHEN** the person taps Goal and pace, picks 0.25 kg and taps Save
- **THEN** a sheet says "Your goal is now ~2,450 kcal a day. These blocks fit it." and compares 6 / 6 / 6
  (~2,140 kcal) with 6 / 7 / 7 (~2,380 kcal) for Training and Rest
- **AND** after Update blocks, "New blocks apply from today" shows and My regimen has 6 / 7 / 7
- **AND** Undo puts back "~2,180 kcal" and 6 / 6 / 6
- **VERIFY** flow `.maestro/profile/goal-offer-update.yaml`

#### Scenario: Keep current blocks leaves only the goal changed

- **GIVEN** Lose weight at 2180 kcal with 6 / 6 / 6 blocks
- **WHEN** the person saves Maintain and taps Keep current blocks
- **THEN** Goal and pace shows "Maintain" and "~2,730 kcal", without a snackbar
- **AND** My regimen still has 6 / 6 / 6
- **VERIFY** flow `.maestro/profile/goal-offer-keep.yaml`

#### Scenario: An own number that fits the blocks is saved without an offer

- **GIVEN** 6 / 6 / 6 blocks
- **WHEN** the person sets their own number 2190 on Your goal and taps Save
- **THEN** no sheet opens, and the row shows "Maintain · Your own number" and "2,190 kcal"
- **AND** Your goal opens with 2190 again
- **VERIFY** flow `.maestro/profile/goal-offer-keep.yaml`

#### Scenario: In Calories and macros the offer shows grams

- **GIVEN** Lose weight with 6 / 6 / 6 blocks, and Tracking set to Calories and macros
- **WHEN** the person saves 0.25 kg a week
- **THEN** the sheet asks "Update your targets?" and compares 180 g with 210 g of carbs, at ~2,450 kcal
- **AND** after Update targets, "New targets apply from today" shows
- **VERIFY** flow `.maestro/profile/goal-offer-macros.yaml`

#### Scenario: Without a goal, the row says Not set and asks About you first

- **GIVEN** an install from before Peak asked for a goal
- **WHEN** the person taps "Goal and pace", which says "Not set"
- **THEN** About you opens, then Your goal with Save
- **VERIFY** manual (unit test `CalculatorViewModelTest` and Profile's preview: onboarding always asks
  for a goal now, so a flow can't reach this state)
