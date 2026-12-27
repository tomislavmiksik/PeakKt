## ADDED Requirements

### Requirement: Data sources and licenses

Profile's "Data sources and licenses" SHALL open a screen that credits USDA FoodData Central, Open Food Facts with its
license, and the illustrations, says what this build reads from and writes to Health Connect, and shows the version, the
build and where data stays. Rows for a website SHALL open its official address in the browser, or say "No browser found".

#### Scenario: The screen names each source and what Peak does with it

- **GIVEN** Profile and settings
- **WHEN** the person taps Data sources and licenses
- **THEN** Food data shows USDA FoodData Central "public domain (CC0)", Open Food Facts "ODbL" and the Open Database License
- **AND** Health Connect says "Peak reads steps, distance, floors, calories, workouts, sleep, heart rate, weight and body
  fat. It writes weight and body fat.", without height
- **AND** Open source shows how many libraries there are, and Illustrations "Storyset by Freepik"
- **AND** the end shows the same version and build as Profile, and says that Android's backup leaves out the progress photos
- **AND** Back returns to Profile
- **VERIFY** flow `.maestro/profile/data-sources.yaml`

#### Scenario: The Health Connect row opens Health Connect

- **GIVEN** Data sources and licenses, on a phone with Health Connect
- **WHEN** the person taps Health Connect
- **THEN** Health Connect's settings open, as from Profile's row
- **VERIFY** flow `.maestro/profile/data-sources.yaml`

#### Scenario: The screen in Croatian

- **GIVEN** Peak in Croatian
- **WHEN** the person opens Izvori podataka i licence
- **THEN** the sections, the Health Connect sentence and the number of libraries are in Croatian
- **VERIFY** flow `.maestro/profile/data-sources-croatian.yaml`

#### Scenario: A phone without a browser

- **GIVEN** a phone where no app opens web pages
- **WHEN** the person taps USDA FoodData Central
- **THEN** "No browser found" shows and Peak stays open
- **VERIFY** manual (a flow can't turn off the emulator's browser; checked by hand with it disabled)

### Requirement: Open source licenses

"Open source licenses" SHALL list every library in the build with its version and license, from a list made when the app is
built. Tapping a library SHALL show its license's text, stored in the app.

#### Scenario: A library's license opens, and Back returns to the same place

- **GIVEN** Data sources and licenses
- **WHEN** the person taps Open source licenses, scrolls to Retrofit and taps it
- **THEN** its row shows "Apache License 2.0", and the screen shows Retrofit, that license's name and its text
- **AND** Back returns to the list at Retrofit, and Back again to Data sources and licenses
- **VERIFY** flow `.maestro/profile/open-source-licenses.yaml`

#### Scenario: The license is readable without internet

- **GIVEN** a phone in airplane mode
- **WHEN** the person opens Retrofit in Open source licenses
- **THEN** the license's text shows
- **VERIFY** flow `.maestro/profile/open-source-licenses.yaml`

## MODIFIED Requirements

### Requirement: Rows for features that come later

Rows for features built in later tickets SHALL be shown greyed out with "Coming soon" and do
nothing when tapped: Back up to Google Drive (its switch off and disabled), Privacy policy
and Terms of use (Decision 1). Tracking is built (TOM-137): its row
shows the current choice and opens the Tracking dialog (`nutrition`, "Tracking choice").
Language is built (TOM-138): its row shows the current language and opens the Language dialog
(`language`).

#### Scenario: Later rows say Coming soon and do nothing

- **GIVEN** Profile and settings
- **WHEN** the person taps Back up to Google Drive, Privacy policy and Terms of use in turn
- **THEN** each shows "Coming soon", the backup switch stays off, and Profile and settings
  stays on screen with no dialog or new screen
- **VERIFY** flow `.maestro/profile/coming-soon.yaml`
