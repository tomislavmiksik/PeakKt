# Spec delta: regimen

## ADDED Requirements

### Requirement: Soft block chips and training days

My regimen's block chips SHALL be soft tinted pills in their macro's colours, and training days
in the weekly schedule SHALL be circles in the activity tint, in light and dark theme.

#### Scenario: Block chips are soft pills

- **GIVEN** the regimen with Training at 4 / 5 / 5 blocks
- **WHEN** My regimen is shown in light theme and in dark theme
- **THEN** Training's chips "4 P", "5 C" and "5 F" are fully rounded, in the protein, carb and fat
  soft tints with their text colours, faint in dark theme
- **VERIFY** manual (colour and shape from the previews and the device's screenshot
  `block-size-1580` of `.maestro/regimen/block-size.yaml`); contrast by `DataColorsTest`

#### Scenario: Training days use the activity tint

- **GIVEN** the default schedule (training Monday, Wednesday, Friday and Sunday)
- **WHEN** My regimen is shown in light theme and in dark theme
- **THEN** those four days' circles are the activity soft tint with its text colour, the same as
  training on Home, and the other days stay neutral
- **VERIFY** manual (colour from the previews and the device's screenshot `block-size-1580` of
  `.maestro/regimen/block-size.yaml`)
