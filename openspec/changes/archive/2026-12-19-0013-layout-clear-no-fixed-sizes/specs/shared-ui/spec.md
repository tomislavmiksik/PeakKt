# Spec delta: shared-ui

## ADDED Requirements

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
