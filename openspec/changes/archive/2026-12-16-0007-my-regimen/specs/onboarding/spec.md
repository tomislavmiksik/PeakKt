# Spec delta: onboarding

## MODIFIED Requirements

### Requirement: Finishing onboarding

Save and start SHALL store the block counts for both day types, with the block sizes used,
and open Home; Manual SHALL finish onboarding without storing blocks and open My regimen.
Either way, the next launch SHALL open on Home.

#### Scenario: Save and start stores both day types' blocks

- **GIVEN** step 2 with Training day at 1700 kcal and Rest day at 1500 kcal
- **WHEN** the person taps Save and start
- **THEN** Home opens, and the stored targets are 4 / 5 / 5 blocks for a training day and
  4 / 4 / 4 for a rest day, with block sizes 25 / 30 / 10 g
- **AND** the app opens on Home when it's started again
- **VERIFY** manual (no screen shows the stored targets until Nutrition today, TOM-115;
  the stored values are checked by a unit test, and the flow
  `.maestro/onboarding/health-connect-later.yaml` checks that Home opens again on relaunch)

#### Scenario: Manual opens My regimen, and Back goes to Home

- **GIVEN** step 2
- **WHEN** the person taps Manual, then Back
- **THEN** My regimen shows Block size 25 / 30 / 10 g, and the Training day and Rest day cards
  show "Not set"
- **AND** Back opens Home, and the app opens on Home when it's started again
- **VERIFY** flow `.maestro/onboarding/calculator-manual.yaml`
