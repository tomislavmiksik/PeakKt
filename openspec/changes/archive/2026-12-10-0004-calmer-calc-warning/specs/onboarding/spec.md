# Spec delta: onboarding

## MODIFIED Requirements

### Requirement: Block suggestion

The calculator SHALL suggest protein, carb and fat blocks for the selected day type from the
calories entered: after a 15% share for hidden macros, the calories split 30 / 40 / 30
between protein, carbs and fat, each rounded to whole blocks. The person SHALL be able to
add or remove any block with − and + on its tile, and the calories field SHALL then show
the blocks' total. Typing new calories SHALL start the split over.

#### Scenario: 1700 kcal suggests 4, 5 and 5 blocks, and the suggestion follows the calories

- **GIVEN** step 2 on a fresh install, Training day selected, with the starting 1700 kcal
- **WHEN** the screen shows, then the person changes the calories to 2000
- **THEN** there is no protein field, and it first shows 4 protein blocks (100 g), 5 carb
  blocks (150 g) and 5 fat blocks (50 g)
- **AND** at 2000 kcal, 5 protein blocks (125 g), 6 carb blocks (180 g), 6 fat blocks (60 g)
- **AND** on Rest day, which keeps its own 1700 kcal, 1500 kcal gives 4, 4 and 4 blocks
- **VERIFY** flow `.maestro/onboarding/calculator-suggestion.yaml`

#### Scenario: Every block can be set by hand, and the calories follow

- **GIVEN** step 2 on a fresh install, Training day, with the suggestion 4, 5 and 5 (a
  block is 100, 120 and 90 kcal with the default sizes)
- **WHEN** the person taps + on protein, + on carbs, then − on fat
- **THEN** after each tap the calories field shows the blocks' total plus 15%, to the
  nearest 10: 1780 kcal (5 protein blocks, 125 g), 1920 kcal (6 carb blocks, 180 g), then
  1820 kcal (4 fat blocks, 40 g)
- **AND** typing 1700 kcal again brings back 4, 5 and 5
- **AND** Save and start stores the counts shown (checked by a unit test)
- **VERIFY** flow `.maestro/onboarding/calculator-adjust.yaml`

#### Scenario: Empty calories disable Save and start

- **GIVEN** step 2 with Training day at 1700 kcal
- **WHEN** the person clears the calories
- **THEN** a message asks for the daily calories, no blocks show, and Save and start is
  disabled
- **VERIFY** flow `.maestro/onboarding/calculator-invalid.yaml`

#### Scenario: Unlikely values show a warning but can still be saved

- **GIVEN** step 2 with Training day at 1700 kcal, without a warning
- **WHEN** the person enters 9000 kcal
- **THEN** the suggestion shows 23 protein, 26 carb and 26 fat blocks, with a warning to
  check the numbers
- **AND** Save and start stays enabled
- **VERIFY** flow `.maestro/onboarding/calculator-warning.yaml`

#### Scenario: The warning reads as a notice, not an error

- **GIVEN** step 2 with Training day at 1700 kcal
- **WHEN** the person enters 9000 kcal, in light and in dark theme
- **THEN** the warning shows on a light neutral box like the macro tiles, with an info icon
  and text in the normal text colour, not in red or pink
- **VERIFY** manual (Maestro can't check colours: review the `calculator-warning-9000`
  screenshot and the calculator's previews in light and dark)
