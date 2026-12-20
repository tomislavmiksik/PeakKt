# Spec delta: shared-ui

## MODIFIED Requirements

### Requirement: Bottom navigation

The app SHALL show a bottom bar with four tabs, Home, Activity, Nutrition and Progress, in
that order, with the current tab highlighted; tapping a tab SHALL open its screen.

#### Scenario: Each tab opens its screen

- **GIVEN** a fresh install that finished onboarding, with Health Connect permissions granted
- **WHEN** the user taps Activity, then Nutrition, then Progress, then Home in the bottom bar
- **THEN** each tap shows that tab selected and its screen: "Activity" as a full-screen empty
  state titled with the tab's name and the body "Coming soon", Nutrition with its "Blocks
  today", Progress with its "Progress" header (the first-day state or the weight card,
  depending on what Health Connect holds), and Home with its "Today's climb" card
- **VERIFY** flow `.maestro/shared-ui/bottom-nav-tabs.yaml`

#### Scenario: Home's nutrition card opens the Nutrition tab

- **GIVEN** Home after onboarding, with no meals logged
- **WHEN** the user taps the "Nutrition today" card
- **THEN** the Nutrition tab is selected and its "Blocks today" shows
- **VERIFY** flow `.maestro/shared-ui/bottom-nav-tabs.yaml`
