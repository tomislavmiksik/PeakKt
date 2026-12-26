## MODIFIED Requirements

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
