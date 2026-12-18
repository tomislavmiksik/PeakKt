# Spec delta: language

## Purpose

Peak's display language: English or Croatian, chosen in Profile's Language dialog or the
phone's App languages setting, with dates, weekdays and numbers that follow it.

## ADDED Requirements

### Requirement: Language dialog

Profile's Language row SHALL show the current choice and open a Language dialog listing
System default (with the language it resolves to underneath), English and Hrvatski, each name
in its own language, with Cancel and OK. Nothing SHALL change until OK.

#### Scenario: Choosing Hrvatski switches Peak to Croatian

- **GIVEN** a phone in English, Peak set to System default, onboarding done, on Profile
- **WHEN** the user taps Language, picks Hrvatski and taps OK
- **THEN** the dialog closes and Profile stays open, with its title and rows in Croatian (the
  `values-hr` text for Profile's title and the Language row's label)
- **AND** the Language row shows "Hrvatski"
- **AND** the bottom navigation and Home show their Croatian labels after going back
- **AND** after closing Peak and opening it again, it is still in Croatian
- **VERIFY** flow `.maestro/language/choose-croatian.yaml`

#### Scenario: Cancel keeps the current language

- **GIVEN** a phone in English, Peak set to System default, on Profile
- **WHEN** the user taps Language, picks Hrvatski and taps Cancel
- **THEN** the dialog closes, Profile is still in English and the row still shows "System
  default"
- **VERIFY** flow `.maestro/language/cancel.yaml`

#### Scenario: System default follows the phone again

- **GIVEN** a phone in English and Peak set to Hrvatski, on Profile
- **WHEN** the user opens the Language dialog
- **THEN** System default shows "English" underneath and Hrvatski is selected
- **WHEN** the user picks System default and taps OK
- **THEN** Profile is in English again and the row shows "System default"
- **VERIFY** flow `.maestro/language/system-default.yaml`

#### Scenario: A phone in Croatian shows Peak in Croatian by default

- **GIVEN** a phone whose language is Croatian, Peak newly installed (System default)
- **WHEN** the user opens Peak
- **THEN** Welcome is in Croatian, and the Language dialog shows "Hrvatski" under System default
- **VERIFY** manual (needs the emulator's system language changed, which would fail every
  other flow; checked once by hand on emulator-5556)

### Requirement: The phone's App languages setting

On Android 13 and later, Peak SHALL appear in the phone's App languages setting with System
default, English and Hrvatski, and that setting and Profile's Language row SHALL always show
the same choice.

#### Scenario: A choice in the phone's settings shows in Peak

- **GIVEN** a phone on Android 13 or later in English, Peak set to System default
- **WHEN** the user opens Settings › Apps › Peak › Language and picks Hrvatski
- **THEN** Peak opens in Croatian and Profile's Language row shows "Hrvatski"
- **AND** after choosing English in Peak's Language dialog, the phone's setting shows English
- **VERIFY** manual (the system Settings screens differ between Android versions and phone
  makers; checked on emulator-5554)

### Requirement: Older Android versions

On Android 11 and 12, the Language dialog SHALL switch Peak's language and keep the choice
across restarts as on later versions.

#### Scenario: Hrvatski on Android 12

- **GIVEN** a phone on Android 12 in English, Peak set to System default
- **WHEN** the user picks Hrvatski in the Language dialog and taps OK, then closes and
  reopens Peak
- **THEN** Peak is in Croatian both times
- **VERIFY** manual (no Android 11 or 12 emulator on this machine; checked once on an
  Android 12 emulator created for it, with the developer's agreement)

### Requirement: Dates and numbers follow the language

Dates, weekday names and decimal numbers SHALL be written the way Peak's chosen language
writes them, whatever the phone's language. Clock times SHALL keep following the phone's
12- or 24-hour setting.

#### Scenario: Croatian dates and decimals

- **GIVEN** a phone in English, Peak set to Hrvatski, onboarding done with block targets
- **WHEN** the user opens Nutrition today, logs +1 protein (25 g at the default block size),
  then sets the protein block to 20 g in My regimen and goes back
- **THEN** the header date reads as Croatian writes it, the weekday and day before the month
  ("utorak, 1. prosinca" on Tuesday 1 December; the flow matches today's date in that form)
- **AND** the protein count shows "1,3 / 4" (25 g ÷ 20 g, one decimal), with a decimal comma
  where English shows "1.3 / 4"
- **VERIFY** flow `.maestro/language/croatian-dates.yaml`

### Requirement: Croatian text everywhere

Every piece of text Peak shows, plurals included, SHALL have a Croatian version, and Croatian
plurals SHALL use Croatian's three forms (one, few, other).

#### Scenario: Croatian plural forms

- **GIVEN** Peak set to Hrvatski and Health Connect holding 1, then 3, then 5 workouts for
  today
- **WHEN** the user opens Home each time
- **THEN** the workouts tile reads "1 trening danas", "3 treninga danas", "5 treninga danas"
- **VERIFY** manual (needs workout records in Health Connect; how flows seed Health Connect is
  still open in AGENTS.md)
