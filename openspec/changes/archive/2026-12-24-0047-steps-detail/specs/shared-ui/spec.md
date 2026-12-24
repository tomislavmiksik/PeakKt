## MODIFIED Requirements

### Requirement: Two-segment switch

Screens that switch between two or three views SHALL use one segment switch (for example Week and
Month, or Day, Week and Month) showing which segment is selected.

#### Scenario: Selecting the other segment

- **GIVEN** a two-segment switch with "Week" selected
- **WHEN** the user taps "Month"
- **THEN** "Month" shows as selected and "Week" doesn't, and TalkBack reads them as tabs
- **VERIFY** manual (no screen uses the switch yet; review the Tabs previews)

#### Scenario: Three segments

- **GIVEN** Steps with "Day" selected
- **WHEN** the user taps "Week"
- **THEN** "Week" shows as selected, and "Day" and "Month" don't
- **VERIFY** flow `.maestro/health-details/steps-week.yaml`
