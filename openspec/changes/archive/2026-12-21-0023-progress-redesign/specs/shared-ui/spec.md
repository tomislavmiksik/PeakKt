# Spec delta: shared-ui

## ADDED Requirements

### Requirement: Soft data colours

PeakTheme SHALL provide a tinted colour family (a line colour, a soft container, the text on
it, and a faint track) for weight, body fat, measurements, goal, activity, sleep and heart, and
SHALL point protein, carbs and fat at the existing macro families, in light and dark theme.
The tints SHALL be muted like the Health Connect step of onboarding; in dark theme tiles SHALL be
a faint tint with the line colour as text, not a solid fill. The error colours SHALL stay for
errors.

#### Scenario: Progress uses the data colours in light and dark

- **GIVEN** Progress with weigh-ins, a goal, body fat and measurements
- **WHEN** it is shown in light theme and in dark theme
- **THEN** the trend line and the Change and Per week tiles use the weight tint, the Body fat
  tile the body fat tint, the goal line and To goal tile the goal tint, and the measurement
  markers and trend lines the measurements tint; the text on each tint keeps at least 4.5:1
  contrast, and nothing uses the error colours
- **VERIFY** manual (colour is reviewed on the previews' screenshots in light and dark,
  `.agents/runs/0023-progress-redesign/mockup/`, and on the device); the contrast is checked by
  `DataColorsTest`

### Requirement: Date switcher

Peak SHALL offer one ◀ date ▶ switcher for screens that show a day: the arrows step a day, ▶ is
disabled on today, and the date reads "Today", "Yesterday" or the weekday and date.

#### Scenario: Stepping through days

- **GIVEN** Progress on today
- **WHEN** the person taps ◀ twice
- **THEN** the date reads the weekday and date of two days ago, and ▶ is enabled
- **AND WHEN** they tap ▶ twice, it reads "Today" and ▶ is disabled
- **VERIFY** flow `.maestro/progress/log-past-day.yaml`

### Requirement: Month calendar

Tapping the switcher's date SHALL open a month calendar as a modal dialog: days with entries as
filled circles, past days without as empty circles, the chosen day solid, today ringed, and
future days greyed and not pickable. Where the screen allows it, a Day | Range switch SHALL let
the person pick a first and last day, shown as a band with the dates written, and apply it.

#### Scenario: Picking a day in the calendar

- **GIVEN** Progress with a weigh-in today and none yesterday
- **WHEN** the person taps the date
- **THEN** the calendar shows the current month, today as a filled ringed circle, yesterday as
  an empty circle and tomorrow greyed out
- **AND WHEN** they tap yesterday, the dialog closes and the date reads "Yesterday"
- **VERIFY** flow `.maestro/progress/calendar-pick-day.yaml`
