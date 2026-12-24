## MODIFIED Requirements

### Requirement: About you

Step 2 of 4, About you, SHALL ask for sex (Male, Female or Other), age, height, weight, how
active the day is outside training (Mostly sitting, On my feet or Physical work) and, optionally, body fat. Weight and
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

#### Scenario: Other leads through onboarding and is saved

- **GIVEN** a fresh install, on About you
- **WHEN** the person picks Other, types age "25", height "186" and weight "94.1", picks On my feet, taps
  Next, picks Lose weight, and finishes onboarding
- **THEN** Edit profile shows Other picked, with Male and Female not picked
- **AND** the same after the app restarts
- **VERIFY** flow `.maestro/onboarding/sex-other.yaml`

### Requirement: Your goal

Step 3 of 4, Your goal, SHALL show Lose weight, Maintain and Gain weight with nothing picked
and Continue disabled. Picking one SHALL expand it with its daily kcal, what that means, the
paces 0.25 to 1 kg a week for Lose and Gain, and "Why this number?"; the others SHALL collapse
to one line with their kcal. The sheet SHALL name the formula and show the steps at rest, ×
activity and ± pace, ending at the formula's estimate. For
Other without body fat it SHALL also explain the middle value.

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

#### Scenario: For Other the sheet explains the middle value

- **GIVEN** Your goal for a person with Other, 25 years, 186 cm, 94.1 kg and On my feet, Lose weight at 0.5 kg
  a week
- **WHEN** the person taps "Why this number?"
- **THEN** the sheet "Why ~2,060 kcal?" says the Mifflin–St Jeor formula has one value for men and one for
  women, and that Peak uses the middle, at most 83 kcal a day from either
- **AND** it shows "At rest" "1,900 kcal", "× 1.375 · On my feet" "2,610 kcal" and "− 550 · 0.5 kg a week"
  "2,060 kcal"
- **AND** with body fat "21.8" the sheet names lean mass (Cunningham) with "At rest" "2,120 kcal", and says
  nothing about men, women or a middle value
- **VERIFY** flow `.maestro/onboarding/sex-other.yaml`

### Requirement: Goal calories

The goal's kcal SHALL be the engine's: energy at rest (measured, else Cunningham with body
fat, else Mifflin–St Jeor) times the activity factor (1.2, 1.375, 1.5), plus 275 kcal a day
per 0.25 kg a week of loss or gain, rounded to 10 kcal. A goal below 1,200 kcal SHALL be
raised to 1,200 with a neutral notice, never in the error colour; the energy at rest is no
floor. For Other, Mifflin–St Jeor SHALL use −78, the middle of its values for men (+5) and women (−161).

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
- **AND** a man of 30, 178 cm and 94 kg, Mostly sitting, losing 0.5 kg a week gets 1,740
  kcal (Tomislav's case, unit test)
- **VERIFY** flow `.maestro/onboarding/goal-sitting.yaml`; unit test `EnergyCalculatorTest`
  for Tomislav's case

#### Scenario: Other gets targets between those for Male and Female

- **GIVEN** About you with Other, 25 years, 186 cm, 94.1 kg and On my feet
- **WHEN** the person taps Next
- **THEN** Lose weight at 0.5 kg shows "~2,060", Maintain "~2,610" and Gain weight at 0.25 kg "~2,890"
- **VERIFY** flow `.maestro/onboarding/sex-other.yaml`
