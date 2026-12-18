# shared-ui Specification

## Purpose

The building blocks every Peak screen shares: screen header, two-segment switch, bottom
navigation, snackbar, pull to refresh, and the full-screen empty state with its illustration
slot. They look the same on every screen because they take every colour, shape, size and
text style from the PeakTheme tokens.

## Requirements

### Requirement: Bottom navigation

The app SHALL show a bottom bar with four tabs, Home, Activity, Nutrition and Progress, in
that order, with the current tab highlighted; tapping a tab SHALL open its screen.

#### Scenario: Each tab opens its screen

- **GIVEN** a fresh install that finished onboarding, with Health Connect permissions granted
- **WHEN** the user taps Activity, then Nutrition, then Progress, then Home in the bottom bar
- **THEN** each tap shows that tab selected and its screen: "Activity" and "Progress" each
  as a full-screen empty state titled with the tab's name and the body "Coming soon",
  Nutrition with its "Blocks today", and Home with its "Today's climb" card
- **VERIFY** flow `.maestro/shared-ui/bottom-nav-tabs.yaml`

#### Scenario: Home's nutrition card opens the Nutrition tab

- **GIVEN** Home after onboarding, with no meals logged
- **WHEN** the user taps the "Nutrition today" card
- **THEN** the Nutrition tab is selected and its "Blocks today" shows
- **VERIFY** flow `.maestro/shared-ui/bottom-nav-tabs.yaml`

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

### Requirement: Snackbar

The app SHALL show short messages in a snackbar with a neutral, success, loading or error
tone, each with its own icon or spinner, and an optional action such as Retry or Undo.

#### Scenario: Pull to refresh on Home ends with a success snackbar

- **GIVEN** Home after onboarding, with Health Connect permissions granted
- **WHEN** the user pulls Home down to refresh
- **THEN** a snackbar shows the success icon and "Updated just now"
- **VERIFY** flow `.maestro/shared-ui/pull-refresh-snackbar.yaml`

#### Scenario: A failed sync shows the error snackbar with Retry

- **GIVEN** Home, and Health Connect fails to read during a refresh
- **WHEN** the refresh ends
- **THEN** a snackbar shows the error icon, "Couldn't sync." (with the age of the shown data
  when there is one) and a Retry action that refreshes again
- **VERIFY** manual (a flow can't make Health Connect fail on the emulator; review the
  Snackbar error previews, and on a device turn Health Connect access off in its settings
  while Home is open, then pull to refresh)

#### Scenario: Loading tone and Undo action

- **GIVEN** a screen that shows a loading message, or one that offers Undo
- **WHEN** the snackbar shows
- **THEN** the loading tone shows a spinner before the text, and Undo shows as the action
- **VERIFY** manual (no screen uses the loading tone or Undo yet; review the Snackbar
  previews)

### Requirement: Pull to refresh

Screens that show Health Connect data SHALL re-sync when pulled down, showing a spinner in
Peak's primary colour until the sync ends.

#### Scenario: Spinner while Health Connect re-syncs

- **GIVEN** Home with Health Connect permissions granted
- **WHEN** the user pulls Home down
- **THEN** a spinner shows at the top until the re-sync ends, then disappears
- **VERIFY** manual (on the emulator the re-sync ends in well under a second, too fast for
  a flow to see the spinner reliably; review the PullRefresh refreshing preview; the end
  of the sync is checked by `.maestro/shared-ui/pull-refresh-snackbar.yaml`)

### Requirement: Empty state

Full-screen empty and error moments SHALL use one empty state: an optional illustration, a
title, a body, and an optional primary action and text action. Illustrations SHALL appear
only there, never inside data cards.

#### Scenario: A detail screen that isn't designed yet shows the empty state

- **GIVEN** Home after onboarding
- **WHEN** the user taps the Sleep tile
- **THEN** a full-screen empty state shows the title "Sleep" and the body "This screen
  isn't designed yet."
- **AND** Back returns to Home
- **VERIFY** flow `.maestro/shared-ui/empty-state-placeholder.yaml`

#### Scenario: Empty state with illustration and actions

- **GIVEN** a full-screen empty or error moment with an illustration, a primary action and
  a text action
- **WHEN** it is shown
- **THEN** the illustration is above the title and body, the primary action is a filled
  button and the text action a text button below it, and each action responds to a tap
- **VERIFY** manual (no screen passes an illustration or actions yet, see the illustration
  decision; review the EmptyState previews)

### Requirement: Two-segment switch

Screens that switch between two views SHALL use a two-segment switch (for example Week and
Month) showing which segment is selected.

#### Scenario: Selecting the other segment

- **GIVEN** a two-segment switch with "Week" selected
- **WHEN** the user taps "Month"
- **THEN** "Month" shows as selected and "Week" doesn't, and TalkBack reads them as tabs
- **VERIFY** manual (no screen uses the switch yet; review the Tabs previews)
