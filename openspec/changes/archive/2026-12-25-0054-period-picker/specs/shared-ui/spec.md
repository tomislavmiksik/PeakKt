## RENAMED Requirements

- FROM: `### Requirement: Date switcher`
- TO: `### Requirement: Date bar`

## MODIFIED Requirements

### Requirement: Date bar

Every screen that shows a day or a period SHALL have the same date bar: an arrow back, the day or period in words,
and an arrow forward. The arrows SHALL move by one whole period. The arrow forward SHALL be off when the period
reaches today, and both SHALL be off for All. TalkBack SHALL read the arrows, the days and the kind of period.

#### Scenario: Stepping through days

- **GIVEN** Nutrition on today
- **WHEN** the person taps the arrow back twice
- **THEN** the date reads the weekday and date of two days ago, and the arrow forward is on
- **AND WHEN** they tap the arrow forward twice, it reads "Today" and that arrow is off
- **VERIFY** flow `.maestro/nutrition/date-past-day.yaml`

#### Scenario: Stepping through whole periods

- **GIVEN** Progress on 1M, ending today
- **WHEN** the person taps the arrow back
- **THEN** the period ends a month ago and the arrow forward is on
- **AND WHEN** they tap the arrow forward, the period ends today and that arrow is off
- **AND** on All both arrows are off
- **VERIFY** flow `.maestro/progress/period-arrows.yaml`

### Requirement: Month calendar

Tapping the date bar SHALL open a dialog with a month calendar: the chosen period as a band, its last day solid,
today ringed, and future days greyed and not pickable. Where the screen knows its days with entries, they SHALL be
filled circles, and past days without any empty ones. Tapping a day SHALL make it the day shown, or the period's
last day, and close the dialog.

#### Scenario: Picking a day in the calendar

- **GIVEN** Progress with a weigh-in today and none yesterday
- **WHEN** the person taps the date
- **THEN** the calendar shows the current month, today as a filled ringed circle, yesterday as
  an empty circle and tomorrow greyed out
- **AND WHEN** they tap yesterday, the dialog closes and the period ends on yesterday
- **VERIFY** flow `.maestro/progress/calendar-pick-day.yaml`

### Requirement: Two-segment switch

Screens that switch between two or three views or values SHALL use one segment switch (for example Side by side and
Slider, or a sex of three) showing which segment is selected. A period isn't one of them: it is in the date's dialog.

#### Scenario: Selecting the other segment

- **GIVEN** a two-segment switch with "Week" selected
- **WHEN** the user taps "Month"
- **THEN** "Month" shows as selected and "Week" doesn't, and TalkBack reads them as tabs
- **VERIFY** manual (review the Tabs previews)

#### Scenario: Three segments

- **GIVEN** About you with its three choices for sex
- **WHEN** the user taps "Other"
- **THEN** "Other" shows as selected, and the other two don't
- **VERIFY** flow `.maestro/onboarding/sex-other.yaml`

## ADDED Requirements

### Requirement: The date bar's words

The date bar SHALL read a day as "Today", "Yesterday" or its weekday and date, a week as its number and days, a month
as its name, and any other period as its first and last day, with the year unless the whole period is in this year.

#### Scenario: Periods in words

- **GIVEN** today is 24 December 2026
- **WHEN** the date bar shows a period
- **THEN** last week reads "Week 51 · Dec 14 – Dec 20", this month "December 2026", 3M "Sep 24 – Dec 24", and 1Y
  "Dec 24, 2025 – Dec 24, 2026"
- **VERIFY** manual (a flow can't set the phone's date); the bar's previews

### Requirement: Period chips in the date's dialog

A screen that shows periods SHALL have them as chips above the calendar in the date bar's dialog, and nowhere else.
A chip SHALL change the period at once and leave the dialog open. Where the screen allows it, a Range chip SHALL let
the person pick a first and last day, with the dates written, and apply them.

#### Scenario: Chips and calendar in one dialog

- **GIVEN** Progress on 3M
- **WHEN** the person taps the date
- **THEN** 1M, 3M, 1Y, All and Range show above the calendar, with 3M picked
- **AND WHEN** they tap 1Y, 1Y is picked, 3M isn't, and the dialog stays open
- **VERIFY** flow `.maestro/progress/chart-ranges.yaml`
