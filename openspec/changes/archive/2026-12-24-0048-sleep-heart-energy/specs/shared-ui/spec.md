## REMOVED Requirements

### Requirement: Empty state

**Reason**: its example, a detail screen that isn't designed yet, no longer exists: all four are built.
**Migration**: replaced by "Full-screen empty state", the same rule with a detail screen without access as
its example.

## ADDED Requirements

### Requirement: Full-screen empty state

Full-screen empty and error moments SHALL use one empty state: an optional illustration, a
title, a body, and an optional primary action and text action. Illustrations SHALL appear
only there, never inside data cards.

#### Scenario: A detail screen without access shows the empty state

- **GIVEN** Home after onboarding, without Health Connect's permissions
- **WHEN** the user taps the Sleep tile
- **THEN** a full-screen empty state shows the title "Peak can't read this yet", why, and Allow
  access
- **AND** Back returns to Home
- **VERIFY** flow `.maestro/shared-ui/empty-state-no-access.yaml`

#### Scenario: Empty state with illustration and actions

- **GIVEN** a full-screen empty or error moment with an illustration, a primary action and
  a text action
- **WHEN** it is shown
- **THEN** the illustration is above the title and body, the primary action is a filled
  button and the text action a text button below it, and each action responds to a tap
- **VERIFY** manual (no screen passes an illustration or actions yet, see the illustration
  decision; review the EmptyState previews)
