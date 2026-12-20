# Spec delta: onboarding

## MODIFIED Requirements

### Requirement: About you

Step 2 of 4, About you, SHALL ask for sex, age, height, weight, how active the day is outside
training (Mostly sitting, On my feet or Physical work) and, optionally, body fat. Weight and
body fat SHALL be pre-filled from Health Connect when it has them; without access a neutral
note SHALL ask to type them in. Next SHALL stay disabled until the required answers are
valid, with a message on each field out of range.

#### Scenario: After Allow, weight and body fat come from Health Connect

- **GIVEN** a fresh install, and Health Connect holding a weight of 94.1 kg and a body fat of
  21.8 % written by another app
- **WHEN** the person taps Connect on step 1 and allows all
- **THEN** About you shows "Step 2 of 4", weight "94.1" with "From Health Connect" under it,
  and, after opening "Have a body composition reading?", body fat "21.8" with "From Health
  Connect"
- **AND** no note about typing values in shows
- **VERIFY** manual (flows can't seed Health Connect records yet, see Open Questions; the
  pre-fill logic is covered by `OnboardingViewModelTest`)

#### Scenario: After Later, About you is empty and Next waits for every answer

- **GIVEN** a fresh install
- **WHEN** the person taps Later on step 1
- **THEN** About you shows "Step 2 of 4", empty fields, the note "Health Connect isn't
  connected, so type these in. Connect later in Profile and Peak keeps your weight up to
  date.", and Next disabled
- **AND** Next stays disabled after picking Male, age "25", height "186" and weight "94.1"
- **AND** the question reads "How active is your day, outside training?" with exactly three
  choices: Mostly sitting, On my feet and Physical work
- **AND** Next is enabled once "On my feet" is picked
- **VERIFY** flow `.maestro/onboarding/about-you-empty.yaml`

#### Scenario: A value out of range shows its message and disables Next

- **GIVEN** About you filled with the sample person (Male, 25 years, 186 cm, 94.1 kg) and On my feet,
  Next enabled
- **WHEN** the person changes weight to "940"
- **THEN** "Enter 35–300 kg" shows under weight, Next is disabled, and no other field shows
  a message
- **AND** with weight "94.1" again and body fat "75", "Enter 3–60 %" shows under body fat and
  Next stays disabled
- **AND** with body fat cleared, Next is enabled (body fat is optional)
- **VERIFY** flow `.maestro/onboarding/about-you-invalid.yaml`

### Requirement: Your goal

Step 3 of 4, Your goal, SHALL show Lose weight, Maintain and Gain weight with nothing picked
and Continue disabled. Picking one SHALL expand it with its daily kcal, what that means, the
paces 0.25 to 1 kg a week for Lose and Gain, and "Why this number?"; the others SHALL collapse
to one line with their kcal. The sheet SHALL name the formula and show the steps at rest, ×
activity and ± pace, ending at Peak's estimate.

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
  "2,180 kcal"
- **AND** after Got it, Back to About you, picking "Physical work" and Next, the sheet for
  Maintain still names Mifflin–St Jeor, with "At rest" "1,980 kcal" and "× 1.5 · Physical
  work" "2,980 kcal"
- **AND** with On my feet and body fat "21.8" instead, it names lean mass (Cunningham), with
  "At rest" "2,120 kcal" and Maintain "~2,910"
- **VERIFY** flow `.maestro/onboarding/goal-why.yaml`

### Requirement: Goal calories

The goal's kcal SHALL be the engine's: energy at rest (measured, else Cunningham with body
fat, else Mifflin–St Jeor) times the activity factor (1.2, 1.375, 1.5), plus 275 kcal a day
per 0.25 kg a week of loss or gain, rounded to 10 kcal. A goal below 1,200 kcal SHALL be
raised to 1,200 with a neutral notice, never in the error colour; the energy at rest is no
floor.

#### Scenario: A goal below the floor is raised to it, with a calm notice

- **GIVEN** About you with Female, age "60", height "155", weight "50" and Mostly sitting
- **WHEN** the person taps Next and picks Lose weight
- **THEN** the card shows "~1,200" with the notice "Peak doesn't suggest less than 1,200 kcal
  a day." on a neutral surface with an info icon
- **AND** 0.25 kg shows "~1,200" with the same notice, and Maintain "~1,210" without it
- **AND** "Why this number?" for Lose at 0.5 kg shows "At rest" "1,010 kcal", "× 1.2 · Mostly
  sitting" "1,210 kcal", "− 550 · 0.5 kg a week" "660 kcal" and "Raised to Peak's floor"
  "1,200 kcal"
- **VERIFY** flow `.maestro/onboarding/goal-floor.yaml` (the notice's colours from its
  screenshot and the previews, checked in the report)

#### Scenario: Mostly sitting gives a moderate target, and the energy at rest is no floor

- **GIVEN** About you with the sample person and Mostly sitting
- **WHEN** the person taps Next and picks Lose weight
- **THEN** the card shows "~1,830" at 0.5 kg and Maintain "~2,380"
- **AND** at 1 kg it shows "~1,280" without the floor notice (below the energy at rest of
  1,980, above 1,200)
- **AND** a man of 30, 186 cm and 94 kg, Mostly sitting, losing 0.5 kg a week gets 1,800
  kcal (Tomislav's case, unit test)
- **VERIFY** flow `.maestro/onboarding/goal-sitting.yaml`; unit test `EnergyCalculatorTest`
  for Tomislav's case

### Requirement: Calculator starts from the goal

Step 4 of 4, the block calculator, SHALL show a "From your goal" row with the goal, the pace
(or "Your own number") and the kcal, and a Change link back to Your goal. The calories of
both day types SHALL start at the goal's kcal, with the blocks suggested from it as today.
Save and start SHALL store the About you answers, the goal and pace, and the goal's kcal (the
own number when one is set) on the profile, with the blocks.

#### Scenario: The calculator starts at the goal's kcal, and Change goes back

- **GIVEN** Your goal for the sample person, Lose weight at 0.5 kg a week
- **WHEN** the person taps Continue
- **THEN** the calculator shows "Step 4 of 4", the row "From your goal" with "Lose weight ·
  0.5 kg a week · ~2,180 kcal", calories "2180", and 6 protein (150 g), 6 carb (180 g) and 6
  fat (60 g) blocks
- **AND** the Rest day tab also shows "2180" and 6, 6 and 6 blocks
- **AND** Change opens Your goal with Lose weight still picked; picking Maintain and Continue
  shows "Maintain · ~2,730 kcal", calories "2730" and 7, 8 and 8 blocks
- **VERIFY** flow `.maestro/onboarding/calculator-from-goal.yaml`

#### Scenario: Save and start keeps the profile, and Nutrition counts down from the goal

- **GIVEN** the calculator for the sample person, Lose weight at 0.5 kg a week
- **WHEN** the person taps Save and start, sets Tracking to Calories and macros and opens
  Nutrition on a Training day
- **THEN** "Macros today" shows "~0 / 2180 kcal" and "2180 kcal to go"
- **AND** Profile's header card shows "186 cm · 94.1 kg", and Edit profile shows Male and
  birth year (this year − 25)
- **AND** after the app restarts, the same holds
- **VERIFY** flow `.maestro/onboarding/save-from-goal.yaml`

### Requirement: Back between steps

System Back SHALL go to the previous step and keep what was entered on About you and Your
goal. On Welcome, and on Home after onboarding, the first Back SHALL show "Press back again
to exit" and keep the app open; a second Back within 2 seconds SHALL leave the app.

#### Scenario: Back from step 2 returns to step 1, then Welcome

- **GIVEN** About you (step 2), reached with Later
- **WHEN** the person presses Back twice
- **THEN** step 1 ("Connect to Health Connect") shows, then Welcome ("A small climb every
  day")
- **VERIFY** flow `.maestro/onboarding/back-between-steps.yaml`

#### Scenario: Back keeps the answers on About you and Your goal

- **GIVEN** the calculator, reached with the sample person, On my feet and Lose weight at
  0.25 kg a week
- **WHEN** the person presses Back, then Back again
- **THEN** Your goal shows Lose weight at 0.25 kg with "~2,450", then About you shows Male,
  "25", "186", "94.1" and On my feet
- **AND** Next and Continue lead back to the calculator with "2450"
- **VERIFY** flow `.maestro/onboarding/back-keeps-answers.yaml`

#### Scenario: Back on Welcome asks before leaving the app

- **GIVEN** a fresh install on Welcome
- **WHEN** the person presses Back once, then again right away
- **THEN** after the first Back, Welcome is still showing with "Press back again to exit"
- **AND** after the second, the app has closed
- **VERIFY** flow `.maestro/onboarding/back-to-exit.yaml`

#### Scenario: Back on Home asks before leaving the app

- **GIVEN** onboarding finished, Home showing
- **WHEN** the person presses Back once, then again right away
- **THEN** after the first Back, Home is still showing with "Press back again to exit"
- **AND** after the second, the app has closed
- **VERIFY** flow `.maestro/shared-ui/back-to-exit-home.yaml`

## ADDED Requirements

### Requirement: Your own number

Under the picked goal, "Set my own number" SHALL open a kcal field filled with Peak's
estimate. A typed number SHALL become the target, shown without "~", with the pace choices
hidden; below 1,200 it SHALL be used as 1,200 with the floor notice, and an empty field or a
number above 6,000 SHALL disable Continue. "Use Peak's estimate" SHALL go back. The
calculator's row SHALL name "Your own number".

#### Scenario: An own number replaces the estimate down to the calculator

- **GIVEN** Your goal for the sample person, Lose weight at 0.5 kg a week ("~2,180")
- **WHEN** the person taps "Set my own number", clears the field and types "1800"
- **THEN** the card shows "1,800" and "Your own number. Peak's estimate: ~2,180.", and no pace
  choices
- **AND** after Continue the calculator shows "Lose weight · Your own number · 1,800 kcal" and
  calories "1800" on both Training day and Rest day
- **AND** after Change and "Use Peak's estimate", the card shows "~2,180" with 0.5 kg
  selected, and Continue gives "Lose weight · 0.5 kg a week · ~2,180 kcal" and "2180"
- **VERIFY** flow `.maestro/onboarding/goal-own-number.yaml`

#### Scenario: An own number below the floor or out of range

- **GIVEN** Your goal for the sample person, Lose weight, "Set my own number" open
- **WHEN** the person types "1000"
- **THEN** the card shows "1,200" with the notice "Peak doesn't suggest less than 1,200 kcal a
  day.", and Continue is enabled
- **AND** with "7000" it shows "Enter up to 6,000 kcal" and Continue is disabled; with the
  field empty Continue is disabled too
- **VERIFY** flow `.maestro/onboarding/goal-own-number-limits.yaml`
