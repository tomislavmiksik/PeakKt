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

### Requirement: Scrolling content ends clear of the bars

Every scrolling screen SHALL let its last element scroll fully into view above the bottom
navigation bar and above a floating button such as Add food, on every screen size and text
size, and SHALL keep a line the person just logged clear of Add food and of the Undo snackbar
above it.

#### Scenario: Home's last button scrolls clear of the bottom bar

- **GIVEN** a fresh install on Home with nothing logged today
- **WHEN** the person scrolls Home to the end
- **THEN** the Nutrition card's "Log first meal" button is shown whole, above the bottom bar
- **AND** tapping it opens Add food
- **VERIFY** flow `.maestro/shared-ui/home-end-clear-of-bottom-bar.yaml`, `.maestro/nutrition/home-card.yaml`

#### Scenario: Home's last button on a small screen and at 1.3 text size

- **GIVEN** a Pixel 7-sized phone (AVD `peak_tom138_api36`), and the phone at text size 1.3
- **WHEN** the person scrolls Home to the end
- **THEN** "Log first meal" is shown whole above the bottom bar
- **VERIFY** manual (Maestro can't change the text size; screenshots with `adb shell settings put system font_scale 1.3` in the report)

#### Scenario: The line just logged isn't covered by Add food

- **GIVEN** Nutrition today with nothing logged, scrolled to the end
- **WHEN** the person taps Fat +1 and the Undo snackbar shows
- **THEN** the "Logged today" line "Added with buttons", its time and "1 F" show whole, above the snackbar and Add food
- **AND** tapping the line's end doesn't open Add food
- **VERIFY** flow `.maestro/nutrition/logged-clear-of-add-food.yaml`

#### Scenario: Nutrition's last line at 1.3 text size

- **GIVEN** Nutrition today with a logged line, and the phone at text size 1.3
- **WHEN** the person scrolls to the end
- **THEN** the whole "Logged today" card is above Add food
- **VERIFY** manual (Maestro can't change the text size; screenshot in the report)

### Requirement: Layouts follow the text size

Screens SHALL size their elements from their content, the space they are given and minimums
for touch targets, never from a fixed width, height or size, and SHALL look as before at the
default text size.

#### Scenario: Screens look the same at the default text size

- **GIVEN** the phone at the default text size (emulator `mak_api36`, 411 dp wide)
- **WHEN** the person opens Welcome, the calculator, Home, Nutrition today, Profile and My regimen
- **THEN** each looks as it did before the change: same avatar, icon containers, buttons, chart, pips and illustrations
- **AND** every existing flow passes
- **VERIFY** manual (before and after screenshots side by side in the report); the full flow suite

#### Scenario: Nothing is clipped at the largest text size

- **GIVEN** the phone at text size 2.0
- **WHEN** the person opens Home, Nutrition today and the calculator
- **THEN** the avatar's initials, icon containers, buttons, the chart's goal label and the calculator's fields show their whole content
- **VERIFY** manual (screenshots at `font_scale 2.0` in the report; the composables' `@PreviewFontScale` previews)

#### Scenario: A new fixed size fails the checks

- **GIVEN** a composable with `Modifier.size(48.dp)`, `.height(dimensionResource(…))` or `.widthIn(max = …)`
- **WHEN** the checks run
- **THEN** detekt reports `FixedLayoutSize` on that line, and allows `heightIn(min = …)`, `height(IntrinsicSize.Min)` and spacers
- **VERIFY** unit test `detekt-rules/src/test/kotlin/dev/tomislavmiksik/peak/detekt/FixedLayoutSizeTest.kt`; `./gradlew detekt` passes on main's sources after the change

### Requirement: Soft data colours

PeakTheme SHALL provide a tinted colour family (a line colour, a soft container, the text on
it, and a faint track) for weight, body fat, measurements, goal, activity, sleep and heart, and
SHALL point protein, carbs and fat at the existing macro families, in light and dark theme.
The tints SHALL be muted like the Health Connect step of onboarding; in dark theme tiles SHALL be
a faint tint with the line colour as text, not a solid fill, for the macro families too. The
error colours SHALL stay for errors.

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

#### Scenario: Macro tints are faint in dark theme

- **GIVEN** dark theme
- **WHEN** a screen fills something with the protein, carbs or fat soft colour
- **THEN** it is a faint tint darker than that macro's container, with the macro's line colour
  as text at 4.5:1 contrast or more
- **VERIFY** manual (no screen uses these yet; TOM-147 is the first); the values are checked by
  `DataColorsTest`

### Requirement: Date bar

Every screen that shows a day or a period SHALL have the same date bar: an arrow back, the day or period in words,
and an arrow forward. The arrows SHALL move by one whole period. The arrow forward SHALL be off when the period
reaches today, and both SHALL be off for All. When the day turns, a period that ended today SHALL move along to the
new day, and days picked by hand SHALL stay. TalkBack SHALL read the arrows, the days and the kind of period.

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

#### Scenario: Only days picked by hand stay when the day turns

- **GIVEN** any screen with the date bar, on a period that ends today
- **WHEN** the screen reads the new day after midnight
- **THEN** a day, a week, a month, 1M, 3M, 6M, 1Y or All ends on the new day
- **AND** a range picked by hand keeps its first and last day
- **VERIFY** manual (a flow can't change the phone's date); checked by `PeriodSelectionTest` for every period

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

### Requirement: Soft error tint

PeakTheme SHALL provide a soft error tint and the text colour on it, kept apart from the data
colours: in dark theme a faint warm tint darker than the error container, with the error colour
as text; in light theme the error container with its text, as today. The text SHALL keep at
least 4.5:1 contrast on it.

#### Scenario: The soft error tint is faint in dark theme and readable

- **GIVEN** dark theme and light theme
- **WHEN** a screen fills an error box with the soft error tint
- **THEN** in dark theme it is about #332B28, darker than the error container (#93000A), with
  #FFB4AB text at 4.5:1 contrast or more; in light theme it is the error container (#FFDAD6)
  with its dark red text
- **VERIFY** unit test `DataColorsTest` (values, darker than the container, contrast); the
  calculator is the first screen to use it (onboarding's "Empty calories show a soft error card
  in dark theme")

### Requirement: Tapping outside a field clears focus

Every screen and sheet with text fields SHALL clear a field's focus and hide the keyboard
when the user taps outside any field, button or other control, through one shared behaviour
rather than each screen's own code. A tap on a control SHALL still do only what the control
does.

#### Scenario: Tapping outside Add food's search hides the keyboard

- **GIVEN** Add food is open with the search field focused and the keyboard up
- **WHEN** the user types "chicken" and taps the title "Add food"
- **THEN** the search field is no longer focused and the keyboard is hidden
- **AND** the field still holds "chicken"
- **VERIFY** flow `.maestro/shared-ui/tap-outside-clears-focus.yaml`

#### Scenario: Tapping outside the grams field in the food sheet

- **GIVEN** the food sheet is open on "Chicken, breast, boneless, skinless, raw"
- **WHEN** the user taps the grams field, types 150 and taps the food's name
- **THEN** the grams field is no longer focused and the preview reads "150 g is 168 kcal"
- **VERIFY** flow `.maestro/shared-ui/tap-outside-clears-focus.yaml`

#### Scenario: Tapping outside a field in My regimen

- **GIVEN** My regimen is open
- **WHEN** the user taps the protein block size field and then the screen's title
- **THEN** the field is no longer focused
- **VERIFY** flow `.maestro/shared-ui/tap-outside-clears-focus.yaml`

### Requirement: Circles, pills and large corners

Icon badges and avatars SHALL be circles, chips and small buttons pills, and containers
(cards, notices, the snackbar) SHALL use the theme's `large` or `extraLarge` corners; sheets
and dialogs keep `extraExtraLarge`, skeleton blocks `small`.

#### Scenario: The snackbar has large corners

- **GIVEN** Add food, with adding a food failing or the scanner unavailable, or Home after a
  pull to refresh
- **WHEN** the snackbar shows
- **THEN** its corners are the theme's `large` (16 dp), not 12 dp
- **VERIFY** manual (a flow can't read shapes; review the Snackbar previews in light and dark)

#### Scenario: The header avatar is a weight tinted circle

- **GIVEN** Home after onboarding, in light and in dark theme
- **WHEN** the header shows
- **THEN** the avatar is a circle filled with the weight tint (the soft green of Home's weight
  badge, a faint tint in dark theme) with its person icon or initials in the weight text
  colour, and tapping it still opens Profile
- **VERIFY** flow `.maestro/shared-ui/header-avatar-profile.yaml` (the tap); manual for the
  colour (ScreenHeader previews in light and dark)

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

### Requirement: Scrolling a form never closes its sheet

A sheet with something to fill in SHALL stay open, with everything entered, however its content is dragged or flicked.
Only its handle, Cancel, Back and a tap outside SHALL close it, after a question when something was changed.

#### Scenario: A quick swipe down in New measurement

- **GIVEN** New measurement with weight "94.6" typed and its content at the top
- **WHEN** the person swipes down quickly over the fields
- **THEN** the sheet stays open and the weight still reads "94.6"
- **AND WHEN** they swipe up to Save and quickly down again, it does too
- **AND WHEN** they tap Cancel and Discard, it closes
- **VERIFY** flow `.maestro/shared-ui/sheet-scroll-keeps.yaml`

#### Scenario: A quick swipe down in Edit profile

- **GIVEN** Edit profile with the name "Ana" typed
- **WHEN** the person swipes down quickly over the fields
- **THEN** the sheet stays open and the name still reads "Ana"
- **VERIFY** flow `.maestro/shared-ui/sheet-scroll-keeps.yaml`

#### Scenario: A quick swipe down in the other forms

- **GIVEN** something entered in Edit goal, a day type, a saved meal or a food's amount
- **WHEN** the person swipes down quickly over the content
- **THEN** the sheet stays open with what was entered
- **VERIFY** flow `.maestro/shared-ui/sheet-scroll-keeps-forms.yaml`

### Requirement: Closing a changed form asks first

A sheet with something to fill in SHALL ask "Discard changes?" before it closes when what it holds differs from what it
opened with, whether by Back, a tap outside, its handle or Cancel. Keep editing SHALL leave it fully open with
everything entered, and Discard SHALL close it and save nothing. Without a difference it SHALL close straight away.
Values Peak fills in SHALL NOT count as a change, and Save SHALL NOT ask.

#### Scenario: New measurement with a weight typed

- **GIVEN** New measurement open from Progress with weight "94.6" typed
- **WHEN** the person taps Cancel
- **THEN** "Discard changes?" shows with "Your changes aren’t saved yet.", Keep editing and Discard
- **AND WHEN** they tap Keep editing, the sheet is open and the weight reads "94.6"
- **AND WHEN** they pull the handle down, or go Back, it asks again, and Keep editing keeps "94.6"
- **AND WHEN** they tap Discard, the sheet closes and the weight card still reads "94.1 kg"
- **VERIFY** flow `.maestro/shared-ui/form-discard-measurement.yaml`

#### Scenario: A form without changes closes straight away

- **GIVEN** New measurement, Edit profile, Edit goal, a day type, a new meal or a food's amount, just opened
- **WHEN** the person goes Back, pulls the handle down, taps outside or taps Cancel
- **THEN** it closes without a question
- **AND** it does too after they change something and change it back, such as + and − on the step goal
- **VERIFY** flow `.maestro/shared-ui/form-discard-measurement.yaml`, `.maestro/shared-ui/form-discard-profile.yaml`, `.maestro/shared-ui/form-discard-goal.yaml`, `.maestro/shared-ui/form-discard-day-type.yaml`, `.maestro/shared-ui/form-discard-meal.yaml`, `.maestro/shared-ui/form-discard-food.yaml`

#### Scenario: Edit profile and Edit goal with changes

- **GIVEN** Edit profile with the name "Ana" typed, or the step goal raised to 10,500
- **WHEN** the person taps Cancel, pulls the handle down, goes Back or taps outside
- **THEN** it asks, and Keep editing keeps "Ana" or 10,500
- **AND WHEN** they tap Discard, Profile shows no name and 10,000 steps
- **VERIFY** flow `.maestro/shared-ui/form-discard-profile.yaml`, `.maestro/shared-ui/form-discard-goal.yaml`

#### Scenario: A day type, a meal and a food's amount with changes

- **GIVEN** Training's protein raised to 5, a new meal named "Chicken lunch", or a food's amount changed to 110 g
- **WHEN** the person goes Back, pulls the handle down, taps outside or taps Cancel
- **THEN** it asks, and Keep editing keeps what was entered
- **AND WHEN** they tap Discard, Training still has 4 P, there is no saved meal, and nothing is logged
- **VERIFY** flow `.maestro/shared-ui/form-discard-day-type.yaml`, `.maestro/shared-ui/form-discard-meal.yaml`, `.maestro/shared-ui/form-discard-food.yaml`

#### Scenario: Save doesn't ask

- **GIVEN** the step goal raised to 10,500
- **WHEN** the person taps Save
- **THEN** the sheet closes without a question, and Profile shows 10,500 steps
- **VERIFY** flow `.maestro/shared-ui/form-discard-goal.yaml`

#### Scenario: The question survives turning the phone

- **GIVEN** the question over New measurement with weight "94.6"
- **WHEN** the phone is turned, or Android ends Peak in the background and the person comes back
- **THEN** the question still shows, and Keep editing shows the sheet with "94.6"
- **VERIFY** manual (Android ending Peak needs adb; steps and screenshots in the report)

### Requirement: Changing the month in the calendar

In the month calendar, swiping left on the month SHALL show the next month and swiping right the previous one, with the
month following the finger. The arrows SHALL do the same. Neither SHALL go past the current month, pick a day, or change
the days already chosen for a range. The dialog SHALL keep its height from month to month, and the month shown SHALL
survive turning the phone.

#### Scenario: Swiping to another month

- **GIVEN** the calendar open on the current month
- **WHEN** the person swipes right on the month
- **THEN** it shows the previous month, the dialog stays open and the next arrow is on
- **AND WHEN** they swipe left twice, it shows the current month and stops there, with the next arrow off
- **AND WHEN** they tap the previous arrow and turn the phone, it still shows the previous month
- **AND WHEN** they tap the 15th there, the dialog closes and the period ends on that day
- **VERIFY** flow `.maestro/progress/calendar-swipe.yaml`

#### Scenario: A range across two months by swiping

- **GIVEN** the calendar open with Range chosen
- **WHEN** the person swipes to the previous month, taps the 20th and swipes back
- **THEN** the 20th is still the chosen first day
- **AND WHEN** they tap the 1st of the current month and Apply, the period runs from the 20th to the 1st
- **VERIFY** flow `.maestro/progress/calendar-swipe-range.yaml`

#### Scenario: Every month takes the same room

- **GIVEN** months of four, five and six weeks
- **WHEN** the calendar shows them
- **THEN** each has six rows, with all its days in them
- **VERIFY** unit test `CalendarMonthsTest`
