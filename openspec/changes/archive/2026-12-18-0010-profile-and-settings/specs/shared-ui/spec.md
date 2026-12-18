# Spec delta: shared-ui

## MODIFIED Requirements

### Requirement: Screen header

Screens SHALL start with a header showing a subtitle above a title, and a trailing avatar
that opens Profile or a settings icon; on Home the subtitle is today's date and the title the
greeting.

#### Scenario: Home header shows the date and greeting, and the avatar opens Profile

- **GIVEN** a fresh install that finished onboarding (no name stored), on the device's
  current date
- **WHEN** Home opens and the user taps the avatar
- **THEN** the header shows today's date as "<weekday>, <month> <day>" (for example
  "Tuesday, December 8") and the title "Hi"
- **AND** the tap opens the Profile screen, titled "Profile and settings", with a Back button
  and no avatar
- **VERIFY** flow `.maestro/shared-ui/header-avatar-profile.yaml`

#### Scenario: Header with a settings icon

- **GIVEN** a screen whose header has the settings variant
- **WHEN** it is shown
- **THEN** a settings icon, read by TalkBack as "Settings", takes the avatar's place
- **VERIFY** manual (no screen uses this variant yet; review the ScreenHeader previews)

