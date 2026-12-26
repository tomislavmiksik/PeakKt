# app-icon Specification

## Purpose

How Peak looks outside the app: its launcher icon, the one-colour version for Android's themed icons, and the
splash screen that shows the icon while Peak opens.

## Requirements

### Requirement: Launcher icon

Peak's launcher icon SHALL be its mark, a P split into sky and mountain by a gap along the ridge, on green
(`#116B56`), and no launcher shape SHALL crop the mark. The mark SHALL sit slightly right of and below the centre of
its outer edges, so that it looks centred: most of a P's weight is up and to the left.

#### Scenario: The icon where Android shows it

- **GIVEN** Peak is installed
- **WHEN** the person sees it in the launcher, the app switcher or Android's app info
- **THEN** the icon is the whole mark on green, in a round and in a rounded-square shape, and looks centred
- **VERIFY** manual (Maestro can't read the pixels of an icon; screenshots in the report)

### Requirement: Themed icon

The icon SHALL have a one-colour version, which Android 13 and later tints with the theme's colours when themed icons
are on.

#### Scenario: Themed icons are on

- **GIVEN** Android 13 or later with themed icons turned on
- **WHEN** the person looks at the home screen
- **THEN** Peak's icon has the theme's colours, and the gap along the ridge still shows
- **VERIFY** manual (a flow can't read colours or turn themed icons on; screenshot in the report)

### Requirement: Splash screen

The splash screen SHALL show the launcher icon, whole and easy to make out, in light and dark theme.

#### Scenario: Opening Peak

- **GIVEN** Peak isn't running
- **WHEN** the person opens it, in light or in dark theme
- **THEN** the splash screen shows the whole mark, clearly visible against the background
- **VERIFY** manual (the splash is gone before a flow can check it; screenshots in the report)
