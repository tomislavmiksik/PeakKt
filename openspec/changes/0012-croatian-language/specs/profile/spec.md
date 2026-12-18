# Spec delta: profile

## MODIFIED Requirements

### Requirement: Rows for features that come later

Rows for features built in later tickets SHALL be shown greyed out with "Coming soon" and do
nothing when tapped: Back up to Google Drive (its switch off and disabled), Privacy policy,
Terms of use, and Data sources and licenses (Decision 1). Tracking is built (TOM-137): its row
shows the current choice and opens the Tracking dialog (`nutrition`, "Tracking choice").
Language is built (TOM-138): its row shows the current language and opens the Language dialog
(`language`).

#### Scenario: Later rows say Coming soon and do nothing

- **GIVEN** Profile and settings
- **WHEN** the person taps Back up to Google Drive, Privacy policy, Terms of use and Data
  sources and licenses in turn
- **THEN** each shows "Coming soon", the backup switch stays off, and Profile and settings
  stays on screen with no dialog or new screen
- **VERIFY** flow `.maestro/profile/coming-soon.yaml`
