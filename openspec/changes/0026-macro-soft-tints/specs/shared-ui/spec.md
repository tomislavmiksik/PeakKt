# Spec delta: shared-ui

## MODIFIED Requirements

### Requirement: Soft data colours

PeakTheme SHALL provide a tinted colour family (a line colour, a soft container, the text on
it, and a faint track) for weight, body fat, measurements, goal, activity, sleep and heart, and
SHALL point protein, carbs and fat at the existing macro families, in light and dark theme.
The tints SHALL be muted like the Health Connect step of onboarding; in dark theme tiles SHALL be
a faint tint with the line colour as text, not a solid fill, for the macro families too. The
error colours SHALL stay for errors.

#### Scenario: Progress uses the data colours in light and dark

- **GIVEN** Progress with weigh-ins, a goal, body fat and measurements
- **WHEN** it is shown in light theme and in dark theme
- **THEN** the trend line and the Change and Per week tiles use the weight tint, the Body fat
  tile the body fat tint, the goal line and To goal tile the goal tint, and the measurement
  markers and trend lines the measurements tint; the text on each tint keeps at least 4.5:1
  contrast, and nothing uses the error colours
- **VERIFY** manual (colour is reviewed on the previews' screenshots in light and dark,
  `.agents/runs/0023-progress-redesign/mockup/`, and on the device); the contrast is checked by
  `DataColorsTest`

#### Scenario: Macro tints are faint in dark theme

- **GIVEN** dark theme
- **WHEN** a screen fills something with the protein, carbs or fat soft colour
- **THEN** it is a faint tint darker than that macro's container, with the macro's line colour
  as text at 4.5:1 contrast or more
- **VERIFY** manual (no screen uses these yet; TOM-147 is the first); the values are checked by
  `DataColorsTest`
