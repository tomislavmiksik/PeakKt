# Spec delta: shared-ui

## ADDED Requirements

### Requirement: Soft error tint

PeakTheme SHALL provide a soft error tint and the text colour on it, kept apart from the data
colours: in dark theme a faint warm tint darker than the error container, with the error colour
as text; in light theme the error container with its text, as today. The text SHALL keep at
least 4.5:1 contrast on it.

#### Scenario: The soft error tint is faint in dark theme and readable

- **GIVEN** dark theme and light theme
- **WHEN** a screen fills an error box with the soft error tint
- **THEN** in dark theme it is about #332B28, darker than the error container (#93000A), with
  #FFB4AB text at 4.5:1 contrast or more; in light theme it is the error container (#FFDAD6)
  with its dark red text
- **VERIFY** unit test `DataColorsTest` (values, darker than the container, contrast); the
  calculator is the first screen to use it (onboarding's "Empty calories show a soft error card
  in dark theme")
