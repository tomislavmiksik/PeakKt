## ADDED Requirements

### Requirement: Height from Health Connect

When Peak has no height, Edit profile SHALL fill in Health Connect's newest one, if it is in range, marked "From Health
Connect" until it is changed. A saved height SHALL never be replaced by a newer record, and Peak SHALL never write height
to Health Connect.

#### Scenario: Height from Health Connect when Peak has none

- **GIVEN** Profile without a saved height, and Health Connect holding a height of 183 cm from another app
- **WHEN** the person opens Edit profile
- **THEN** height shows "183" with "From Health Connect" under it
- **AND** with height in ft and in it shows 6 ft and 0 in, with the same note
- **AND** Save shows "6 ft 0 in" on the header card
- **VERIFY** flow `.maestro/profile/height-from-health-connect.yaml`

#### Scenario: A height out of range isn't filled in

- **GIVEN** Profile without a saved height, and Health Connect's newest height is 260 cm
- **WHEN** the person opens Edit profile
- **THEN** height is empty, without a message, and a typed "186" can be saved
- **VERIFY** flow `.maestro/profile/height-from-health-connect.yaml`

#### Scenario: A typed height stays after a newer record

- **GIVEN** the height 186 cm typed in Peak
- **WHEN** another app writes 190 cm to Health Connect, and the person opens Profile again
- **THEN** the header card still shows "186 cm · 94.1 kg"
- **AND** Edit profile shows "186" without "From Health Connect"
- **VERIFY** flow `.maestro/profile/height-typed-stays.yaml`

#### Scenario: A failed read leaves height to type in

- **GIVEN** Profile without a saved height, and Health Connect failing when Peak reads
- **WHEN** the person opens Edit profile
- **THEN** height is empty and can be typed and saved
- **VERIFY** manual (a flow can't make Health Connect fail; unit tests `HealthConnectHeightTest`, `ProfileViewModelTest`)

## MODIFIED Requirements

### Requirement: Health Connect row

The Your data card SHALL show whether Peak can read from Health Connect: Connected, which opens
Health Connect's settings, where Peak's permissions are; Not connected, with an inline Connect that asks for the
permissions; or Not installed, with Get Health Connect. Connected SHALL mean that Peak can read steps: height is optional,
and Peak SHALL NOT ask again for it.

#### Scenario: Connect from Profile

- **GIVEN** Peak launched with Health Connect permissions denied
- **WHEN** the person opens Profile
- **THEN** the Health Connect row reads "Not connected" with a Connect button
- **AND WHEN** they tap Connect and allow all in Health Connect's screen, the row reads
  "Connected"
- **AND WHEN** they tap the row, Health Connect's settings open
- **VERIFY** flow `.maestro/profile/health-connect-connect.yaml`

#### Scenario: Without Health Connect, the row offers to get it

- **GIVEN** a phone without Health Connect (Android 13 emulator `peak_api33`)
- **WHEN** the person opens Profile
- **THEN** the Health Connect row reads "Not installed" with a "Get Health Connect" button
- **AND** tapping it leaves Peak for Health Connect's store page
- **VERIFY** flow `.maestro/profile/health-connect-missing.yaml` (tag `no-health-connect`)

#### Scenario: Connected before Peak read height

- **GIVEN** Peak with every Health Connect permission except height, as after an update, 12,400 steps today and a height of
  183 cm in Health Connect
- **WHEN** the person opens Home, then Profile, then Edit profile without a saved height
- **THEN** Home shows 12,400 steps and nothing asks to connect
- **AND** the Health Connect row reads "Connected" without Connect
- **AND** height is empty, without "From Health Connect"
- **VERIFY** flow `.maestro/profile/height-not-allowed.yaml`

### Requirement: Data sources and licenses

Profile's "Data sources and licenses" SHALL open a screen that credits USDA FoodData Central, Open Food Facts with its
license, and the illustrations, says what this build reads from and writes to Health Connect, and shows the version, the
build and where data stays. Rows for a website SHALL open its official address in the browser, or say "No browser found".

#### Scenario: The screen names each source and what Peak does with it

- **GIVEN** Profile and settings
- **WHEN** the person taps Data sources and licenses
- **THEN** Food data shows USDA FoodData Central "public domain (CC0)", Open Food Facts "ODbL" and the Open Database License
- **AND** Health Connect says "Peak reads steps, distance, floors, calories, workouts, sleep, heart rate, height,
  weight and body fat. It writes weight and body fat."
- **AND** Open source shows how many libraries there are, and Illustrations "Storyset by Freepik"
- **AND** the end shows the same version and build as Profile, and says that Google's backup leaves out the progress photos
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
