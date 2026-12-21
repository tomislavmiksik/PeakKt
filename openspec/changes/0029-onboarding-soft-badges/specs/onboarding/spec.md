# Spec delta: onboarding

## ADDED Requirements

### Requirement: Soft colours on onboarding

Step 1's icon badges SHALL be circles filled with their kind of data's soft tint (activity,
sleep, heart, and the body colour chosen in the proposal), never the error colours, faint in
dark theme. The calculator's card for empty or out-of-range calories SHALL stay an error, on a
soft error tint in dark theme instead of a solid error container.

#### Scenario: Health Connect badges are soft circles in the data colours

- **GIVEN** a fresh install on step 1 (Health Connect), in light theme and in dark theme
- **WHEN** the five rows show
- **THEN** each icon sits in a circle: Steps and distance and Workouts in the activity tint
  (green), Sleep in the sleep tint (blue), Heart rate in the heart tint (rose), and Weight and
  body fat in the body fat tint (rose; the colour the proposal's open decision recommends)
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
