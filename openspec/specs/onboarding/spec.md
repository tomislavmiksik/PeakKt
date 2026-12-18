# onboarding Specification

## Purpose

The first-launch screens: Welcome, connecting Health Connect, and the block calculator
that sets the daily block targets for training and rest days, ending on Home.

## Requirements

### Requirement: Welcome and step 1

On a fresh install the app SHALL open on Welcome, with one button, Get started, and no step
dots or Skip. Get started SHALL open the Health Connect step, which lists the five kinds of
data Peak reads and what each is used for.

#### Scenario: A fresh install opens on Welcome, and Next opens step 1

- **GIVEN** a fresh install (no stored data)
- **WHEN** the app starts
- **THEN** Welcome shows "A small climb every day", with a "Get started" button, and no
  "Skip" button and no step dots
- **AND** after tapping Get started, "Step 1 of 2" and "Connect to Health Connect" show, with
  the rows "Steps and distance", "Sleep", "Heart rate" and "Workouts" labelled "Read",
  "Weight and body fat" labelled "Read and write", and the buttons Connect and Later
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

### Requirement: Finishing onboarding

Save and start SHALL store the block counts for both day types, with the block sizes used,
and open Home. Manual SHALL open My regimen as a step of onboarding, without the bottom bar
and without storing blocks: Back SHALL return to step 2 as it was left, and Done SHALL finish
onboarding and open Home. Either way, once onboarding is finished, the next launch SHALL open
on Home.

#### Scenario: Save and start stores both day types' blocks

- **GIVEN** step 2 with Training day at 1700 kcal and Rest day at 1500 kcal
- **WHEN** the person taps Save and start
- **THEN** Home opens, and the stored targets are 4 / 5 / 5 blocks for a training day and
  4 / 4 / 4 for a rest day, with block sizes 25 / 30 / 10 g
- **AND** the app opens on Home when it's started again
- **VERIFY** manual (no screen shows the stored targets until Nutrition today, TOM-115;
  the stored values are checked by a unit test, and the flow
  `.maestro/onboarding/health-connect-later.yaml` checks that Home opens again on relaunch)

#### Scenario: Manual opens My regimen, and Back returns to step 2

- **GIVEN** step 2 with Training day at 2000 kcal
- **WHEN** the person taps Manual
- **THEN** My regimen shows Block size 25 / 30 / 10 g, and the Training day and Rest day cards
  show "Not set", with no bottom bar
- **AND** Back returns to step 2, which still shows 2000 kcal
- **VERIFY** flow `.maestro/onboarding/calculator-manual.yaml`

#### Scenario: Done on My regimen finishes onboarding

- **GIVEN** My regimen, opened by Manual on step 2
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
