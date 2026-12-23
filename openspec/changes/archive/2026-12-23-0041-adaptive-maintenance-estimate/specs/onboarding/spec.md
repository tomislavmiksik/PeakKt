## MODIFIED Requirements

### Requirement: Your goal

Step 3 of 4, Your goal, SHALL show Lose weight, Maintain and Gain weight with nothing picked
and Continue disabled. Picking one SHALL expand it with its daily kcal, what that means, the
paces 0.25 to 1 kg a week for Lose and Gain, and "Why this number?"; the others SHALL collapse
to one line with their kcal. The sheet SHALL name the formula and show the steps at rest, ×
activity and ± pace, ending at the formula's estimate.

#### Scenario: The sample person's targets for each goal and pace

- **GIVEN** About you filled with the sample person and On my feet
- **WHEN** the person taps Next
- **THEN** Your goal shows "Step 3 of 4", the three cards, and Continue disabled
- **AND** after tapping Lose weight it shows "~2,180", "kcal a day" and "About 0.5 kg a
  week.", with 0.5 kg selected, and Continue enabled
- **AND** Lose shows "~2,450" at 0.25 kg, "~1,900" with "About 0.75 kg a week. Harder to keep
  up." at 0.75 kg and "~1,630" at 1 kg
- **AND** Maintain shows "~2,730" and "Keeps your weight about where it is."
- **AND** Gain weight shows "~3,000" with 0.25 kg selected, "~3,280" at 0.5 kg, "~3,550" at
  0.75 kg and "~3,830" at 1 kg
- **VERIFY** flow `.maestro/onboarding/goal-sample.yaml`

#### Scenario: Why this number? shows the steps and names the formula

- **GIVEN** Your goal for the sample person, Lose weight at 0.5 kg a week
- **WHEN** the person taps "Why this number?"
- **THEN** the sheet "Why ~2,180 kcal?" names the Mifflin–St Jeor formula and shows "At
  rest" "1,980 kcal", "× 1.375 · On my feet" "2,730 kcal" and "− 550 · 0.5 kg a week"
  "2,180 kcal", and no line about the food log and weigh-ins
- **AND** after Got it, Back to About you, picking "Physical work" and Next, the sheet for
  Maintain still names Mifflin–St Jeor, with "At rest" "1,980 kcal" and "× 1.5 · Physical
  work" "2,980 kcal"
- **AND** with On my feet and body fat "21.8" instead, it names lean mass (Cunningham), with
  "At rest" "2,120 kcal" and Maintain "~2,910"
- **VERIFY** flow `.maestro/onboarding/goal-why.yaml`
