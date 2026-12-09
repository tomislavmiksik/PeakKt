# Spec delta: onboarding

## Purpose

The first-launch screens: Welcome, connecting Health Connect, and the block calculator
that sets the daily block targets for training and rest days, ending on Home.

## ADDED Requirements

### Requirement: Welcome and step 1

On a fresh install the app SHALL open on Welcome, and Next or Skip SHALL open the Health
Connect step, which lists the five kinds of data Peak reads and what each is used for.

#### Scenario: A fresh install opens on Welcome, and Next opens step 1

- **GIVEN** a fresh install (no stored data)
- **WHEN** the app starts
- **THEN** Welcome shows "A small climb every day", with Next and Skip
- **AND** after tapping Next, "Step 1 of 2" and "Connect to Health Connect" show, with the
  rows "Steps and distance", "Sleep", "Heart rate" and "Workouts" labelled "Read", "Weight
  and body fat" labelled "Read and write", and the buttons Connect and Later
- **VERIFY** flow `.maestro/onboarding/welcome-to-step-one.yaml`

### Requirement: Health Connect never blocks onboarding

Whether the person allows access, denies it, or taps Later, onboarding SHALL go on to the
block calculator, and Home SHALL afterwards show the state that matches the access given.

#### Scenario: Allowing access goes on to the calculator, and Home shows the climb

- **GIVEN** a fresh install with no Health Connect permissions granted to Peak
- **WHEN** the person taps Connect, allows all in Health Connect's permission screen, then
  taps Save and start
- **THEN** the calculator shows "Step 2 of 2" after the permission screen closes
- **AND** Home shows "Today's climb" and no "Your climb starts with Health Connect" prompt
- **VERIFY** flow `.maestro/onboarding/health-connect-allow.yaml`

#### Scenario: Denying access goes on to the calculator, and Home asks again

- **GIVEN** a fresh install with no Health Connect permissions granted to Peak
- **WHEN** the person taps Connect, then "Don't allow" in Health Connect's permission
  screen, then Save and start
- **THEN** the calculator shows "Step 2 of 2"
- **AND** Home shows "Your climb starts with Health Connect" with "Connect Health Connect"
- **VERIFY** flow `.maestro/onboarding/health-connect-deny.yaml`

#### Scenario: Later skips the permission screen

- **GIVEN** a fresh install with no Health Connect permissions granted to Peak
- **WHEN** the person taps Later on step 1, then Save and start
- **THEN** the calculator shows "Step 2 of 2" without Health Connect's permission screen
  opening
- **AND** Home shows "Your climb starts with Health Connect"
- **VERIFY** flow `.maestro/onboarding/health-connect-later.yaml`

#### Scenario: Without Health Connect, step 1 offers to get it and Later still goes on

- **GIVEN** a fresh install on an Android 11 to 13 phone without the Health Connect app
- **WHEN** the person opens step 1
- **THEN** it says Health Connect isn't installed, and the main button is "Get Health
  Connect", which opens Health Connect in Google Play
- **AND** Later opens step 2, and after Save and start Home shows "Health Connect isn't
  installed"
- **VERIFY** flow `.maestro/onboarding/health-connect-missing.yaml` on emulator-5556
  (`peak_api33`, Android 13 without Health Connect; tagged `no-health-connect`)

### Requirement: Block suggestion

The calculator SHALL suggest protein, carb and fat blocks for the selected day type from
the calories and protein entered, splitting what is left 75 / 25 between carbs and fat, and
SHALL update the suggestion as they change. The person SHALL be able to set the carb and
fat blocks by hand with − and + on their tiles; the grams and total follow, and Reset to
suggestion brings the suggested counts back.

#### Scenario: The canvas's values suggest 7, 5 and 2 blocks, and the suggestion follows the inputs

- **GIVEN** step 2 on a fresh install, Training day selected, with the starting values
  1700 kcal and 170 g protein
- **WHEN** the screen shows, then the person changes protein to 200
- **THEN** it first shows 7 protein blocks (175 g), 5 carb blocks (150 g), 2 fat blocks
  (20 g) and about 1700 kcal
- **AND** after the change, 8 protein blocks (200 g), 5 carb blocks (150 g), 2 fat blocks
  (20 g) and about 1800 kcal
- **AND** on Rest day with 1500 kcal and 170 g protein, 7, 4 and 2 blocks and about
  1600 kcal
- **VERIFY** flow `.maestro/onboarding/calculator-suggestion.yaml`

#### Scenario: Carb and fat blocks can be set by hand, and Reset brings back the suggestion

- **GIVEN** step 2 on a fresh install, Training day, with the suggestion 7, 5 and 2
- **WHEN** the person taps + on carbs and − on fat
- **THEN** it shows 7 protein blocks, 6 carb blocks (180 g), 1 fat block (10 g) and about
  1700 kcal; one more + on carbs shows 7 carb blocks (210 g) and about 1900 kcal
- **AND** Reset to suggestion shows 5 and 2 again and goes away
- **AND** changing calories or protein also starts over from the suggestion, and Save and
  start stores the counts shown
- **VERIFY** flow `.maestro/onboarding/calculator-adjust.yaml`

#### Scenario: Protein worth more than the calories disables Save and start

- **GIVEN** step 2 with Training day at 1700 kcal
- **WHEN** the person enters 450 g protein (1800 kcal), and then clears the calories
- **THEN** a message says protein alone is more than the calories, and Save and start is
  disabled
- **AND** with calories empty, a message asks for calories and Save and start stays
  disabled
- **VERIFY** flow `.maestro/onboarding/calculator-invalid.yaml`

#### Scenario: Unlikely values show a warning but can still be saved

- **GIVEN** step 2 with Training day at 170 g protein and 75 / 25
- **WHEN** the person enters 9000 kcal
- **THEN** the suggestion shows 44 carb blocks and 20 fat blocks, with a warning to check
  the numbers
- **AND** Save and start stays enabled
- **VERIFY** flow `.maestro/onboarding/calculator-warning.yaml`

### Requirement: Finishing onboarding

Save and start SHALL store the block counts for both day types, with the block sizes used,
and open Home; Manual SHALL finish onboarding without storing blocks and open My regimen.
Either way, the next launch SHALL open on Home.

#### Scenario: Save and start stores both day types' blocks

- **GIVEN** step 2 with Training day at 1700 kcal / 170 g / 75 and Rest day at 1500 kcal /
  170 g / 75
- **WHEN** the person taps Save and start
- **THEN** Home opens, and the stored targets are 7 / 5 / 2 blocks for a training day and
  7 / 4 / 2 for a rest day, with block sizes 25 / 30 / 10 g
- **AND** the app opens on Home when it's started again
- **VERIFY** manual (no screen shows the stored targets until Nutrition today, TOM-115;
  the stored values are checked by a unit test, and the flow
  `.maestro/onboarding/health-connect-later.yaml` checks that Home opens again on relaunch)

#### Scenario: Manual opens My regimen, and Back goes to Home

- **GIVEN** step 2
- **WHEN** the person taps Manual, then Back
- **THEN** a "My regimen" screen shows that it's coming soon
- **AND** Back opens Home, and the app opens on Home when it's started again
- **VERIFY** flow `.maestro/onboarding/calculator-manual.yaml`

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

System Back SHALL go to the previous step. On Welcome, and on Home after onboarding, the
first Back SHALL show "Press back again to exit" and keep the app open; a second Back within
2 seconds SHALL leave the app.

#### Scenario: Back from step 2 returns to step 1, then Welcome

- **GIVEN** step 2, reached with Later
- **WHEN** the person presses Back twice
- **THEN** step 1 ("Connect to Health Connect") shows, then Welcome ("A small climb every
  day")
- **VERIFY** flow `.maestro/onboarding/back-between-steps.yaml`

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
