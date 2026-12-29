# onboarding Specification

## Purpose

The first-launch screens: Welcome, connecting Health Connect, and the block calculator
that sets the daily block targets for training and rest days, ending on Home.

## Requirements

### Requirement: Welcome and step 1

On a fresh install the app SHALL open on Welcome, with one button, Get started, and no step
dots or Skip. Get started SHALL open the Health Connect step, "Step 1 of 4", which lists the
five kinds of data Peak reads and what each is used for.

#### Scenario: A fresh install opens on Welcome, and Next opens step 1

- **GIVEN** a fresh install (no stored data)
- **WHEN** the app starts
- **THEN** Welcome shows "A small climb every day", with a "Get started" button, and no
  "Skip" button and no step dots
- **AND** after tapping Get started, "Step 1 of 4" and "Connect to Health Connect" show, with
  the rows "Steps and distance", "Sleep", "Heart rate" and "Workouts" labelled "Read",
  "Weight, body fat and height" labelled "Read and write" with "Height is only read.", and the buttons Connect and Later
- **VERIFY** flow `.maestro/onboarding/welcome-to-step-one.yaml`

### Requirement: Health Connect never blocks onboarding

Whether the person allows access, denies it, or taps Later, onboarding SHALL go on to About
you, and Home SHALL afterwards show the state that matches the access given.

#### Scenario: Allowing access goes on to the calculator, and Home shows the climb

- **GIVEN** a fresh install with no Health Connect permissions granted to Peak
- **WHEN** the person taps Connect, allows all in Health Connect's permission screen, fills
  About you with the sample person and On my feet, picks Maintain, then taps Save and start
- **THEN** About you shows "Step 2 of 4" after the permission screen closes, and the
  calculator "Step 4 of 4"
- **AND** Home shows "Today's climb" and no "Your climb starts with Health Connect" prompt
- **VERIFY** flow `.maestro/onboarding/health-connect-allow.yaml`

#### Scenario: Denying access goes on to the calculator, and Home asks again

- **GIVEN** a fresh install with no Health Connect permissions granted to Peak
- **WHEN** the person taps Connect, then "Don't allow" in Health Connect's permission
  screen, fills About you with the sample person, picks Maintain, then Save and start
- **THEN** About you shows "Step 2 of 4" with the note about typing values in, and the
  calculator "Step 4 of 4"
- **AND** Home shows "Your climb starts with Health Connect" with "Connect Health Connect"
- **VERIFY** flow `.maestro/onboarding/health-connect-deny.yaml`

#### Scenario: Later skips the permission screen

- **GIVEN** a fresh install with no Health Connect permissions granted to Peak
- **WHEN** the person taps Later on step 1, fills About you with the sample person, picks
  Maintain, then Save and start
- **THEN** About you shows "Step 2 of 4" without Health Connect's permission screen opening,
  and the calculator "Step 4 of 4"
- **AND** Home shows "Your climb starts with Health Connect"
- **VERIFY** flow `.maestro/onboarding/health-connect-later.yaml`

#### Scenario: Without Health Connect, step 1 offers to get it and Later still goes on

- **GIVEN** a fresh install on an Android 11 to 13 phone without the Health Connect app
- **WHEN** the person opens step 1
- **THEN** it says Health Connect isn't installed, and the main button is "Get Health
  Connect", which opens Health Connect in Google Play
- **AND** Later opens About you with the note about typing values in, and after filling it,
  Maintain and Save and start, Home shows "Health Connect isn't installed"
- **VERIFY** flow `.maestro/onboarding/health-connect-missing.yaml` on emulator-5556
  (`peak_api33`, Android 13 without Health Connect; tagged `no-health-connect`)

### Requirement: Block suggestion

The calculator SHALL suggest protein, carb and fat blocks for the selected day type from the
calories entered: after a 15% share for hidden macros, the calories split 30 / 40 / 30
between protein, carbs and fat, each rounded to whole blocks. The calories SHALL start at
the goal's kcal. The person SHALL be able to add or remove any block with − and + on its
tile, and the calories field SHALL then show the blocks' total. Typing new calories SHALL
start the split over.

#### Scenario: 1700 kcal suggests 4, 5 and 5 blocks, and the suggestion follows the calories

- **GIVEN** the calculator (step 4) on a fresh install, Training day selected, with the
  calories changed to 1700 (helper `.maestro/_peak/to-calculator.yaml`)
- **WHEN** the screen shows, then the person changes the calories to 2000
- **THEN** there is no protein field, and it first shows 4 protein blocks (100 g), 5 carb
  blocks (150 g) and 5 fat blocks (50 g)
- **AND** at 2000 kcal, 5 protein blocks (125 g), 6 carb blocks (180 g), 6 fat blocks (60 g)
- **AND** on Rest day, which keeps its own calories, 1500 kcal gives 4, 4 and 4 blocks
- **VERIFY** flow `.maestro/onboarding/calculator-suggestion.yaml`

#### Scenario: Every block can be set by hand, and the calories follow

- **GIVEN** the calculator on a fresh install, Training day at 1700 kcal, with the
  suggestion 4, 5 and 5 (a block is 100, 120 and 90 kcal with the default sizes)
- **WHEN** the person taps + on protein, + on carbs, then − on fat
- **THEN** after each tap the calories field shows the blocks' total plus 15%, to the
  nearest 10: 1780 kcal (5 protein blocks, 125 g), 1920 kcal (6 carb blocks, 180 g), then
  1820 kcal (4 fat blocks, 40 g)
- **AND** typing 1700 kcal again brings back 4, 5 and 5
- **AND** Save and start stores the counts shown (checked by a unit test)
- **VERIFY** flow `.maestro/onboarding/calculator-adjust.yaml`

#### Scenario: Empty calories disable Save and start

- **GIVEN** the calculator with Training day at 1700 kcal
- **WHEN** the person clears the calories
- **THEN** a message asks for the daily calories, no blocks show, and Save and start is
  disabled
- **VERIFY** flow `.maestro/onboarding/calculator-invalid.yaml`

#### Scenario: Unlikely values show a warning but can still be saved

- **GIVEN** the calculator with Training day at 1700 kcal, without a warning
- **WHEN** the person enters 9000 kcal
- **THEN** the suggestion shows 23 protein, 26 carb and 26 fat blocks, with a warning to
  check the numbers
- **AND** Save and start stays enabled
- **VERIFY** flow `.maestro/onboarding/calculator-warning.yaml`

#### Scenario: The warning reads as a notice, not an error

- **GIVEN** the calculator with Training day at 1700 kcal
- **WHEN** the person enters 9000 kcal, in light and in dark theme
- **THEN** the warning shows on a light neutral box like the macro tiles, with an info icon
  and text in the normal text colour, not in red or pink
- **VERIFY** manual (Maestro can't check colours: review the `calculator-warning-9000`
  screenshot and the calculator's previews in light and dark)

### Requirement: Finishing onboarding

Save and start SHALL store the block counts for both day types, with the block sizes used,
and the profile answers from About you and Your goal, and open Home. Manual SHALL open My
regimen as a step of onboarding, without the bottom bar and without storing blocks: Back
SHALL return to the calculator as it was left, and Done SHALL store the profile answers,
finish onboarding and open Home. Either way, once onboarding is finished, the next launch
SHALL open on Home.

#### Scenario: Save and start stores both day types' blocks

- **GIVEN** the calculator with Training day at 1700 kcal and Rest day at 1500 kcal
- **WHEN** the person taps Save and start
- **THEN** Home opens, and the stored targets are 4 / 5 / 5 blocks for a training day and
  4 / 4 / 4 for a rest day, with block sizes 25 / 30 / 10 g
- **AND** the app opens on Home when it's started again
- **VERIFY** manual (the stored values are checked by a unit test; Nutrition's flows, which
  start from `.maestro/_peak/start-on-nutrition.yaml`, show these targets, and the flow
  `.maestro/onboarding/health-connect-later.yaml` checks that Home opens again on relaunch)

#### Scenario: Manual opens My regimen, and Back returns to step 2

- **GIVEN** the calculator with Training day at 2000 kcal
- **WHEN** the person taps Manual
- **THEN** My regimen shows Block size 25 / 30 / 10 g, and the Training day and Rest day cards
  show "Not set", with no bottom bar
- **AND** Back returns to the calculator (step 4), which still shows 2000 kcal
- **VERIFY** flow `.maestro/onboarding/calculator-manual.yaml`

#### Scenario: Done on My regimen finishes onboarding

- **GIVEN** My regimen, opened by Manual on the calculator
- **WHEN** the person taps Done
- **THEN** Home opens
- **AND** the app opens on Home when it's started again
- **VERIFY** flow `.maestro/onboarding/calculator-manual-done.yaml`

### Requirement: Existing data survives the update

Updating from a version without block targets SHALL keep the data already stored on the
phone: the profile, measurements and progress photos.

#### Scenario: Measurements and photos are still there after the update

- **GIVEN** the app from `main` installed and onboarded, with a name in the profile, one
  measurement and one progress photo stored
- **WHEN** this change's build is installed over it
- **THEN** the app opens on Home (no onboarding again), and the name, the measurement and
  the photo are still there
- **VERIFY** manual (installing one build over another is outside Maestro; the 3 → 4
  migration is also checked by a Room migration test)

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
- **THEN** "Macros today" shows "0 / 2180 kcal" and "2180 kcal to go"
- **AND** Profile's header card shows "186 cm · 94.1 kg", and Edit profile shows Male and
  birth year (this year − 25)
- **AND** after the app restarts, the same holds
- **VERIFY** flow `.maestro/onboarding/save-from-goal.yaml`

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

### Requirement: Soft colours on onboarding

Step 1's icon badges SHALL be circles filled with their kind of data's soft tint (activity,
sleep, heart, and body fat for the weight and body fat row), never the error colours, faint in
dark theme. The calculator's card for empty or out-of-range calories SHALL stay an error, on a
soft error tint in dark theme instead of a solid error container.

#### Scenario: Health Connect badges are soft circles in the data colours

- **GIVEN** a fresh install on step 1 (Health Connect), in light theme and in dark theme
- **WHEN** the five rows show
- **THEN** each icon sits in a circle: Steps and distance and Workouts in the activity tint
  (green), Sleep in the sleep tint (blue), Heart rate in the heart tint (rose), and Weight and
  body fat in the body fat tint (rose)
- **AND** in dark theme the circles are faint tints with the icon in the tint's line colour,
  not solid blocks; in light theme they are the pale fills of today
- **AND** the rows' names and Read / Read and write labels are unchanged
- **VERIFY** flow `.maestro/onboarding/welcome-to-step-one.yaml` (rows and labels unchanged);
  manual for colour and shape (review the step's previews in light and dark and the flow's
  `welcome-to-step-one-step-one` screenshot); unit test `HealthConnectRowColorsTest` checks
  each row's family

#### Scenario: Heart rate reads as data, not as an error

- **GIVEN** step 1 in dark theme
- **WHEN** the Heart rate row shows
- **THEN** its badge is the faint rose heart tint with a rose heart icon, not the dark red
  error container (#93000A)
- **VERIFY** unit test `HealthConnectRowColorsTest` (no row uses the scheme's error colours);
  manual (review the dark preview)

#### Scenario: Empty calories show a soft error card in dark theme

- **GIVEN** the calculator with Training day at 1700 kcal, in dark theme (helper
  `.maestro/_peak/to-calculator.yaml`)
- **WHEN** the person clears the calories
- **THEN** "Enter your daily calories." shows in the error colour (#FFB4AB) on a faint warm tint
  (about #332B28), not on a solid dark red card, no blocks show, and Save and start is disabled
- **AND** in light theme the card keeps today's pale pink with dark red text
- **VERIFY** flow `.maestro/onboarding/calculator-invalid.yaml` (message and disabled Save and
  start unchanged); manual for colour (review the calculator's invalid preview in light and
  dark and the flow's `calculator-invalid-calories` screenshot)

### Requirement: Height in About you

When Peak has no height, About you SHALL fill in Health Connect's newest one, if it is in range, marked "From Health
Connect" until it is changed. It SHALL never replace a typed height, and a failed read SHALL leave the field to type in.

#### Scenario: Height comes from Health Connect, and can be changed

- **GIVEN** a fresh install that may read Health Connect, where another app wrote a height of 183 cm
- **WHEN** the person gets to About you
- **THEN** height shows "183" with "From Health Connect" under it
- **AND** after typing "186" instead, "From Health Connect" is gone
- **AND** after onboarding, Profile shows "186 cm · 94.1 kg"
- **VERIFY** flow `.maestro/onboarding/height-from-health-connect.yaml`

### Requirement: Mountains on Your goal

The picked card on Your goal SHALL show a mountain with a trail and a flag, drawn in the style and theme colours of Home's
mountain: Lose winds down into the valley, Maintain runs level along a ridge, and Gain climbs to the summit. The picture
SHALL have a text alternative, and SHALL NOT stand for real progress.

#### Scenario: Each goal has its own mountain

- **GIVEN** Your goal for the sample person
- **WHEN** the person picks Lose weight, then Maintain, then Gain weight
- **THEN** the picked card's picture is described as "A trail winding gently down a hillside", then "A trail running level
  along a ridge", then "A trail climbing up to a summit flag", and the other two cards have none
- **VERIFY** flow `.maestro/onboarding/goal-mountains.yaml`

#### Scenario: The mountains follow the theme

- **GIVEN** the phone in dark theme
- **WHEN** the person picks each goal
- **THEN** mountain, trail and flag stay easy to tell apart, in dark theme's muted colours
- **VERIFY** manual (colours and shapes are judged by eye, from screenshots in light and dark)
