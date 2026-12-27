# profile Specification

## Purpose

Profile and settings: the person's name, height, birth year and sex, their step, cardio and
goal weight targets, their units, the Health Connect connection, and the app's version and
feedback link, each shown with its saved value and changed in place.

## Requirements

### Requirement: Profile and settings screen

The Home avatar SHALL open "Profile and settings", showing a header card with the avatar in a
soft tinted circle, then Goals, Nutrition, Your data (Health Connect, Import and export, Back up
to Google Drive), Preferences (Units, Language) and About cards, each with its saved value in the
person's units. Each row of Your data and Preferences SHALL start with a soft tinted circle icon.
Back SHALL return to the screen it was opened from.

#### Scenario: A new install's Profile shows the defaults

- **GIVEN** a fresh install that finished onboarding with the sample person on About you
  (186 cm, 94.1 kg), with Health Connect permissions granted, no name or goal weight saved,
  and units kg, cm and km
- **WHEN** the person taps the avatar on Home
- **THEN** "Profile and settings" shows the header card "Add your name" and "186 cm · 94.1
  kg"
- **AND** Goals shows Steps "10,000", Cardio "120 min" and Goal weight "Not set"
- **AND** Your data shows Health Connect "Connected", Import and export "CSV files, from Hevy or
  another phone" and Back up to Google Drive, in that order
- **AND** Preferences shows Units "kg · cm · km" and Language "System default"
- **AND** About shows Version "1.0.0 (build 1)" (the `VERSION_NAME` in `version.properties`)
- **AND** the screenshots show the tinted icon circles (heart, arrows, cloud, ruler, translate)
  and the avatar's soft circle, in light and dark theme (checked against the previews)
- **VERIFY** flow `.maestro/profile/overview.yaml` (needs emulator-5554's Health Connect working
  again for "Connected")

#### Scenario: My regimen opens from Profile, and Back returns

- **GIVEN** Profile and settings, opened from Home
- **WHEN** the person taps My regimen, then Back, then Back again
- **THEN** My regimen opens, the first Back returns to Profile and settings, and the second
  to Home with "Today's climb"
- **VERIFY** flow `.maestro/profile/navigation.yaml`

### Requirement: Edit profile

The edit button on the header card SHALL open the Edit profile sheet with name, height, birth
year and sex (Male, Female or Other). Save SHALL store them in Peak and update the header card and Home's greeting;
Cancel SHALL change nothing. Height SHALL be typed in centimetres, or in feet and inches when
height is in ft and in, and stored in centimetres.

#### Scenario: Saving the profile updates the header card and Home's greeting

- **GIVEN** a new install with no name saved, About you's 186 cm and 94.1 kg, and height in cm
- **WHEN** the person opens Edit profile, types "Ana", changes height to "168" and birth year
  to "1990", picks Female and taps Save
- **THEN** the header card shows "Ana" with the initial "A" and "168 cm · 94.1 kg"
- **AND** after Back, Home's title reads "Hi, Ana"
- **AND** opening Edit profile again, changing the name to "Eva" and tapping Cancel and Discard
  still shows "Ana"
- **AND** after the app restarts, Profile still shows "Ana" and "168 cm · 94.1 kg"
- **VERIFY** flow `.maestro/profile/edit-profile.yaml`

#### Scenario: Height in feet and inches

- **GIVEN** height set to ft and in in the Units dialog, and About you's 94.1 kg
- **WHEN** the person opens Edit profile, changes height to 5 ft and 6 in and taps Save
- **THEN** the header card shows "5 ft 6 in · 94.1 kg"
- **AND** after switching height to cm in the Units dialog, it shows "168 cm · 94.1 kg"
- **AND** typing 12 in shows "Enter 0–11 in" and keeps Save disabled
- **VERIFY** flow `.maestro/profile/edit-profile-feet-inches.yaml`

#### Scenario: Invalid values keep Save disabled

- **GIVEN** the Edit profile sheet with height in cm (TOM-133, Decision 3)
- **WHEN** the person changes height to "30"
- **THEN** "Enter 100–250 cm" shows under the height field, in the error colour, and Save is
  disabled
- **AND** with height "168" and birth year "1900", "Enter a birth year for ages 13 to 100"
  shows under birth year and Save stays disabled
- **AND** with birth year "1990" both errors are gone and Save is enabled
- **VERIFY** flow `.maestro/profile/edit-profile-invalid.yaml`

#### Scenario: Other is saved, and Goal and pace and Recalculate use it

- **GIVEN** onboarding finished with the sample person (Male, 25, 186 cm, 94.1 kg, On my feet) and Maintain
  "~2,730 kcal"
- **WHEN** the person opens Edit profile, picks Other and taps Save
- **THEN** Edit profile shows Other picked when it opens again
- **AND** Goal and pace shows Maintain "~2,610", and its "Why this number?" says Peak uses the middle
- **AND** Recalculate opens About you with Other picked, and after Lose weight at 0.5 kg and Save, Profile
  shows "~2,060 kcal"
- **VERIFY** flow `.maestro/profile/edit-sex-other.yaml`

#### Scenario: The choices and the explanation in Croatian

- **GIVEN** Peak in Croatian, with Maintain picked
- **WHEN** the person opens Edit profile
- **THEN** the choices read "Muško", "Žensko" and "Drugo"
- **AND** after picking Drugo and saving, "Zašto ovaj broj?" on Goal and pace says "Peak uzima sredinu"
- **VERIFY** flow `.maestro/profile/edit-sex-croatian.yaml`

### Requirement: Goals

Steps, Cardio and Goal weight SHALL each open the Edit goal sheet with a − / + stepper. Save
SHALL store the goal and show it on Profile; Home's climb card SHALL use the step goal. Goal
weight SHALL be stored in kilograms and shown in the person's weight unit.

#### Scenario: Raising the step and cardio goals

- **GIVEN** a new install, with goals of 10,000 steps and 120 min of cardio
- **WHEN** the person taps Steps, taps + once and Save, then taps Cardio, taps + once and Save
- **THEN** Goals shows Steps "10,500" and Cardio "130 min"
- **AND** Home's climb card counts toward 10,500 steps
- **AND** both are still there after the app restarts
- **VERIFY** flow `.maestro/profile/edit-goals.yaml`

#### Scenario: Goal weight in pounds

- **GIVEN** weight set to lb, no goal weight, and About you's weigh-in of 94.1 kg (186 cm)
- **WHEN** the person taps Goal weight
- **THEN** the sheet starts at "207 lb" (the latest weigh-in rounded to the 1 lb step)
- **AND WHEN** they tap − four times and Save, Goal weight reads "203.0 lb" and the header card
  "186 cm · 207.5 lb · goal 203.0 lb"
- **AND** after switching weight to kg in the Units dialog, both read "92.1 kg" (header card
  "186 cm · 94.1 kg · goal 92.1 kg")
- **VERIFY** flow `.maestro/profile/goal-weight-lb.yaml`

### Requirement: Units dialog

The Units row SHALL show the three unit settings, such as "kg · cm · km", and open a dialog
that sets weight (kg or lb), height (cm or ft and in) and distance (km or mi), each on its
own. OK SHALL save the three settings, and Cancel SHALL change none.

#### Scenario: Each unit is set on its own in the Units dialog

- **GIVEN** units kg, cm and km, and a goal weight of 90 kg
- **WHEN** the person opens Units, switches Weight to lb and taps OK
- **THEN** the Units row reads "lb · cm · km" and Goal weight "198.4 lb"
- **AND WHEN** they open Units again, switch Distance to mi and tap Cancel, the row still
  reads "lb · cm · km"
- **AND** after the app restarts, the row still reads "lb · cm · km"
- **VERIFY** flow `.maestro/profile/units.yaml`

### Requirement: Health Connect row

The Your data card SHALL show whether Peak can read from Health Connect: Connected, which opens
Health Connect's settings, where Peak's permissions are; Not connected, with an inline Connect that asks for the
permissions; or Not installed, with Get Health Connect. Connected SHALL mean that Peak can read steps: height is optional,
and Peak SHALL NOT ask again for it.

#### Scenario: Connect from Profile

- **GIVEN** Peak launched with Health Connect permissions denied
- **WHEN** the person opens Profile
- **THEN** the Health Connect row reads "Not connected" with a Connect button
- **AND WHEN** they tap Connect and allow all in Health Connect's screen, the row reads
  "Connected"
- **AND WHEN** they tap the row, Health Connect's settings open
- **VERIFY** flow `.maestro/profile/health-connect-connect.yaml`

#### Scenario: Without Health Connect, the row offers to get it

- **GIVEN** a phone without Health Connect (Android 13 emulator `peak_api33`)
- **WHEN** the person opens Profile
- **THEN** the Health Connect row reads "Not installed" with a "Get Health Connect" button
- **AND** tapping it leaves Peak for Health Connect's store page
- **VERIFY** flow `.maestro/profile/health-connect-missing.yaml` (tag `no-health-connect`)

#### Scenario: Connected before Peak read height

- **GIVEN** Peak with every Health Connect permission except height, as after an update, 12,400 steps today and a height of
  183 cm in Health Connect
- **WHEN** the person opens Home, then Profile, then Edit profile without a saved height
- **THEN** Home shows 12,400 steps and nothing asks to connect
- **AND** the Health Connect row reads "Connected" without Connect
- **AND** height is empty, without "From Health Connect"
- **VERIFY** flow `.maestro/profile/height-not-allowed.yaml`

### Requirement: Rows for features that come later

Rows for features built in later tickets SHALL be shown greyed out with "Coming soon" and do
nothing when tapped: Back up to Google Drive (its switch off and disabled), Privacy policy
and Terms of use (Decision 1). Tracking is built (TOM-137): its row
shows the current choice and opens the Tracking dialog (`nutrition`, "Tracking choice").
Language is built (TOM-138): its row shows the current language and opens the Language dialog
(`language`).

#### Scenario: Later rows say Coming soon and do nothing

- **GIVEN** Profile and settings
- **WHEN** the person taps Back up to Google Drive, Privacy policy and Terms of use in turn
- **THEN** each shows "Coming soon", the backup switch stays off, and Profile and settings
  stays on screen with no dialog or new screen
- **VERIFY** flow `.maestro/profile/coming-soon.yaml`

### Requirement: Send feedback

Send feedback SHALL open the email app with a new message to Peak's feedback address and the
subject "Peak feedback <version> (build <n>)". Without an email app, Peak SHALL show "No email
app found" in a snackbar.

#### Scenario: Send feedback opens the email app

- **GIVEN** a phone with an email app set up
- **WHEN** the person taps Send feedback
- **THEN** a new email opens addressed to Peak's feedback address with the subject "Peak
  feedback 1.0.0 (build 1)"
- **AND** on a phone with no email app, Profile shows "No email app found" instead
- **VERIFY** manual (the emulator's email app needs an account and is outside Peak; the intent
  and the fallback are covered by `ProfileViewModelTest`)

### Requirement: Saved snackbar and Undo

Every save from Edit profile, Edit goal or the Units dialog SHALL close it and show "Profile
saved" with Undo; Undo SHALL put back the values from before that save (TOM-133, Decision 3).

#### Scenario: Profile saved, and Undo puts the old goal back

- **GIVEN** a step goal of 10,000
- **WHEN** the person raises it to 10,500 and taps Save
- **THEN** the sheet closes and the snackbar reads "Profile saved" with Undo
- **AND WHEN** they tap Undo, Steps reads "10,000" again, also after the app restarts
- **VERIFY** flow `.maestro/profile/save-undo.yaml`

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

### Requirement: Maintenance measured from the food log and weigh-ins

Your goal opened from Profile SHALL work out maintenance from the logged kcal and the change in the
7-day average weight, blended with the formula: 20% measured at 14 counted days, up to 80% at 28.
Today, the first 7 days of a new target and days with implausibly little food SHALL not count, and
less than 80% of days logged or too few weigh-ins SHALL leave the formula. "Why this number?" SHALL
say which is in use. Nothing SHALL change without Save, and an own number SHALL win over it.

#### Scenario: Without a food log, the number comes from the formula

- **GIVEN** the sample person (25 years, 186 cm, 94.1 kg, On my feet) with Lose weight at 0.5 kg a week
  and nothing logged
- **WHEN** they open Goal and pace and tap "Why this number?"
- **THEN** the sheet "Why ~2,180 kcal?" says "This number comes from the formula."
- **VERIFY** flow `.maestro/profile/measured-gaps.yaml`

#### Scenario: Four counted weeks are mostly measured

- **GIVEN** the sample person, 2,000 kcal logged on each of the last 35 days, and a weight falling 0.5 kg
  a week to 94.1 kg
- **WHEN** they open Goal and pace
- **THEN** Maintain shows "~2,590" and Lose weight at 0.5 kg "~2,040"
- **AND** "Why this number?" says "Mostly measured from 28 days of your food log and weigh-ins, partly
  from the formula." and shows "× 1.375 · On my feet" "2,730 kcal", "With your food log and weigh-ins"
  "2,590 kcal" and "− 550 · 0.5 kg a week" "2,040 kcal"
- **VERIFY** flow `.maestro/profile/measured-four-weeks.yaml`

#### Scenario: Nothing changes without Save, and the number stays after it

- **GIVEN** the four counted weeks above, with the goal saved at 2,180 kcal
- **WHEN** the person goes back from Your goal without Save
- **THEN** Goal and pace still shows "~2,180 kcal"
- **AND** after Save and Update blocks it shows "~2,040 kcal", and Your goal opened again still
  suggests "~2,040"
- **VERIFY** flow `.maestro/profile/measured-four-weeks.yaml`

#### Scenario: Two counted weeks are mostly the formula

- **GIVEN** the sample person, 2,000 kcal logged on each of the last 21 days, and 0.3 kg lost between the
  last two weeks
- **WHEN** they open Goal and pace and tap "Why this number?"
- **THEN** the sheet "Why ~2,100 kcal?" says "Mostly from the formula, partly measured from 14 days of
  your food log and weigh-ins." and shows "With your food log and weigh-ins" "2,650 kcal"
- **VERIFY** flow `.maestro/profile/measured-two-weeks.yaml`

#### Scenario: Gaps in the food log leave the formula

- **GIVEN** the four weeks above, but every third day has only a breakfast of 300 kcal
- **WHEN** the person opens Goal and pace and taps "Why this number?"
- **THEN** the sheet "Why ~2,180 kcal?" says "This number comes from the formula."
- **VERIFY** flow `.maestro/profile/measured-gaps.yaml`

#### Scenario: An own number wins over the measured one

- **GIVEN** the four counted weeks above, and an own number of 1,800 kcal saved on Your goal
- **WHEN** the person opens Goal and pace again
- **THEN** it shows "1,800" and "Your own number. Peak's estimate: ~2,040."
- **VERIFY** flow `.maestro/profile/measured-own-number.yaml`

### Requirement: Data sources and licenses

Profile's "Data sources and licenses" SHALL open a screen that credits USDA FoodData Central, Open Food Facts with its
license, and the illustrations, says what this build reads from and writes to Health Connect, and shows the version, the
build and where data stays. Rows for a website SHALL open its official address in the browser, or say "No browser found".

#### Scenario: The screen names each source and what Peak does with it

- **GIVEN** Profile and settings
- **WHEN** the person taps Data sources and licenses
- **THEN** Food data shows USDA FoodData Central "public domain (CC0)", Open Food Facts "ODbL" and the Open Database License
- **AND** Health Connect says "Peak reads steps, distance, floors, calories, workouts, sleep, heart rate, height,
  weight and body fat. It writes weight and body fat."
- **AND** Open source shows how many libraries there are, and Illustrations "Storyset by Freepik"
- **AND** the end shows the same version and build as Profile, and says that Google's backup leaves out the progress photos
- **AND** Back returns to Profile
- **VERIFY** flow `.maestro/profile/data-sources.yaml`

#### Scenario: The Health Connect row opens Health Connect

- **GIVEN** Data sources and licenses, on a phone with Health Connect
- **WHEN** the person taps Health Connect
- **THEN** Health Connect's settings open, as from Profile's row
- **VERIFY** flow `.maestro/profile/data-sources.yaml`

#### Scenario: The screen in Croatian

- **GIVEN** Peak in Croatian
- **WHEN** the person opens Izvori podataka i licence
- **THEN** the sections, the Health Connect sentence and the number of libraries are in Croatian
- **VERIFY** flow `.maestro/profile/data-sources-croatian.yaml`

#### Scenario: A phone without a browser

- **GIVEN** a phone where no app opens web pages
- **WHEN** the person taps USDA FoodData Central
- **THEN** "No browser found" shows and Peak stays open
- **VERIFY** manual (a flow can't turn off the emulator's browser; checked by hand with it disabled)

### Requirement: Open source licenses

"Open source licenses" SHALL list every library in the build with its version and license, from a list made when the app is
built. Tapping a library SHALL show its license's text, stored in the app.

#### Scenario: A library's license opens, and Back returns to the same place

- **GIVEN** Data sources and licenses
- **WHEN** the person taps Open source licenses, scrolls to Retrofit and taps it
- **THEN** its row shows "Apache License 2.0", and the screen shows Retrofit, that license's name and its text
- **AND** Back returns to the list at Retrofit, and Back again to Data sources and licenses
- **VERIFY** flow `.maestro/profile/open-source-licenses.yaml`

#### Scenario: The license is readable without internet

- **GIVEN** a phone in airplane mode
- **WHEN** the person opens Retrofit in Open source licenses
- **THEN** the license's text shows
- **VERIFY** flow `.maestro/profile/open-source-licenses.yaml`

### Requirement: Height from Health Connect

When Peak has no height, Edit profile SHALL fill in Health Connect's newest one, if it is in range, marked "From Health
Connect" until it is changed. A saved height SHALL never be replaced by a newer record, and Peak SHALL never write height
to Health Connect.

#### Scenario: Height from Health Connect when Peak has none

- **GIVEN** Profile without a saved height, and Health Connect holding a height of 183 cm from another app
- **WHEN** the person opens Edit profile
- **THEN** height shows "183" with "From Health Connect" under it
- **AND** with height in ft and in it shows 6 ft and 0 in, with the same note
- **AND** Save shows "6 ft 0 in" on the header card
- **VERIFY** flow `.maestro/profile/height-from-health-connect.yaml`

#### Scenario: A height out of range isn't filled in

- **GIVEN** Profile without a saved height, and Health Connect's newest height is 260 cm
- **WHEN** the person opens Edit profile
- **THEN** height is empty, without a message, and a typed "186" can be saved
- **VERIFY** flow `.maestro/profile/height-from-health-connect.yaml`

#### Scenario: A typed height stays after a newer record

- **GIVEN** the height 186 cm typed in Peak
- **WHEN** another app writes 190 cm to Health Connect, and the person opens Profile again
- **THEN** the header card still shows "186 cm · 94.1 kg"
- **AND** Edit profile shows "186" without "From Health Connect"
- **VERIFY** flow `.maestro/profile/height-typed-stays.yaml`

#### Scenario: A failed read leaves height to type in

- **GIVEN** Profile without a saved height, and Health Connect failing when Peak reads
- **WHEN** the person opens Edit profile
- **THEN** height is empty and can be typed and saved
- **VERIFY** manual (a flow can't make Health Connect fail; unit tests `HealthConnectHeightTest`, `ProfileViewModelTest`)
