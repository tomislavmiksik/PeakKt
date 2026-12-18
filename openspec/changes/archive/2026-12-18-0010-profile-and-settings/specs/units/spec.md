# Spec delta: units

## MODIFIED Requirements

### Requirement: Unit settings

Peak SHALL store three unit settings, each chosen on its own: weight (kg or lb), height (cm, or
feet and inches) and distance (km or mi), with kg, cm and km for a new install. Changing one
SHALL leave the other two as they are.

#### Scenario: A new install uses kg, cm and km

- **GIVEN** a new install that finished onboarding
- **WHEN** the person opens Home
- **THEN** weight is in kg, height in cm and distance in km
- **VERIFY** flow `.maestro/profile/overview.yaml` (Profile's Units row reads "kg · cm · km"), plus `UserRepositoryImplTest` and `PeakPreferencesDataSourceTest`

#### Scenario: Each unit is chosen on its own

- **GIVEN** kg, cm and km
- **WHEN** weight is set to lb
- **THEN** weight is in lb, and height is still in cm and distance in km
- **AND WHEN** distance is set to mi, weight is still in lb and height in cm
- **AND WHEN** height is set to ft and in, then back to cm, weight and distance don't change
- **AND** the settings are still there after the app restarts
- **VERIFY** flow `.maestro/profile/units.yaml` (Profile's Units dialog), plus `UserRepositoryImplTest` and `PeakPreferencesDataSourceTest` for the height round trip
