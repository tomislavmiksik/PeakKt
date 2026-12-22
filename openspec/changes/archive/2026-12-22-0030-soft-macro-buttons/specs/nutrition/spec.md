# Spec delta: nutrition

## ADDED Requirements

### Requirement: Soft macro buttons

Each macro's +½ button on Nutrition SHALL use the macro's soft tint with its text colour (a
faint tint in dark theme), +1 SHALL keep the solid macro colour, and the last meal chip SHALL be
a neutral pill.

#### Scenario: +½ is a soft tint and +1 solid, in light and dark

- **GIVEN** a Training day in Blocks, and again in Calories and macros
- **WHEN** Nutrition is shown in light theme and in dark theme
- **THEN** each +½ (or "+15 g") button is its macro's soft tint with the macro's text colour,
  faint in dark theme rather than a solid green, blue or brown block, and each +1 is the solid
  macro colour
- **AND** tapping +½ on Carbs still shows "½ / 5"
- **VERIFY** manual (colour from the previews in light and dark and from the device's screenshot
  `log-blocks-rows` of `.maestro/nutrition/log-blocks.yaml`, which checks the count); contrast
  by `DataColorsTest`

#### Scenario: The last meal chip is a neutral pill

- **GIVEN** a last meal time of 19:00 saved in My regimen
- **WHEN** Nutrition shows today
- **THEN** the chip "Last meal by 19:00" is fully rounded, on a neutral surface with muted text
- **VERIFY** manual (shape from the previews and the device's screenshot of
  `.maestro/regimen/eating-window.yaml`)
