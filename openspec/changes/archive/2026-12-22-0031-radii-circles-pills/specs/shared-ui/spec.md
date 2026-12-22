# Spec delta: shared-ui

## ADDED Requirements

### Requirement: Circles, pills and large corners

Icon badges and avatars SHALL be circles, chips and small buttons pills, and containers
(cards, notices, the snackbar) SHALL use the theme's `large` or `extraLarge` corners; sheets
and dialogs keep `extraExtraLarge`, skeleton blocks `small`.

#### Scenario: The snackbar has large corners

- **GIVEN** Add food, with adding a food failing or the scanner unavailable, or Home after a
  pull to refresh
- **WHEN** the snackbar shows
- **THEN** its corners are the theme's `large` (16 dp), not 12 dp
- **VERIFY** manual (a flow can't read shapes; review the Snackbar previews in light and dark)

#### Scenario: The header avatar is a weight tinted circle

- **GIVEN** Home after onboarding, in light and in dark theme
- **WHEN** the header shows
- **THEN** the avatar is a circle filled with the weight tint (the soft green of Home's weight
  badge, a faint tint in dark theme) with its person icon or initials in the weight text
  colour, and tapping it still opens Profile
- **VERIFY** flow `.maestro/shared-ui/header-avatar-profile.yaml` (the tap); manual for the
  colour (ScreenHeader previews in light and dark)
