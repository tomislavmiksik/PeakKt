# Spec delta: profile

## MODIFIED Requirements

### Requirement: Rows for features that come later

Rows for features built in later tickets SHALL be shown greyed out with "Coming soon" and do
nothing when tapped: Tracking, Back up to Google Drive (its switch off and disabled), Privacy
policy, Terms of use, and Data sources and licenses (Decision 1). Language is no longer one of
them: it shows the current language and opens the Language dialog (TOM-138, spec `language`).

#### Scenario: Later rows say Coming soon and do nothing

- **GIVEN** Profile and settings
- **WHEN** the person taps Tracking, Back up to Google Drive, Privacy policy, Terms of use and
  Data sources and licenses in turn
- **THEN** each shows "Coming soon", the backup switch stays off, and Profile and settings
  stays on screen with no dialog or new screen
- **VERIFY** flow `.maestro/profile/coming-soon.yaml`
