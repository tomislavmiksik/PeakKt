## MODIFIED Requirements

### Requirement: First day on Progress

The weight typed on onboarding's About you SHALL be Peak's first weigh-in, so after onboarding
the Progress tab SHALL open on the weight card with it. While Peak holds no weigh-in and no
measurement, the Progress tab SHALL show a full-screen empty state, "Your progress starts here",
with Log first weigh-in, which opens the New measurement sheet, and Add measurements.

#### Scenario: Progress opens on About you's weigh-in

- **GIVEN** a fresh install that finished onboarding with Health Connect permissions denied and
  weight "94.1" kg on About you, so Peak holds that one weigh-in
- **WHEN** the person taps Progress in the bottom bar
- **THEN** the weight card reads "94.1 kg", not labelled "Health Connect", and "Your progress
  starts here" doesn't show
- **AND WHEN** they tap New measurement, the sheet opens with "Today", an empty weight field and
  "last 94.1 kg" under it, and + fills it with "94.1"
- **AND WHEN** they tap Cancel and Discard, the weight card still reads "94.1 kg", and Home's weight card
  reads "94.1 kg"
- **VERIFY** flow `.maestro/progress/first-day.yaml`

#### Scenario: Without any weigh-in or measurement, Progress shows the empty state

- **GIVEN** Peak with no weigh-in and no measurement (onboarding always saves one, so only
  Peak's data can be in this state, not a person who went through onboarding)
- **WHEN** Progress loads
- **THEN** it is the first day: "Your progress starts here" with "Log first weigh-in" and "Add
  measurements"
- **VERIFY** manual (onboarding saves About you's weigh-in, so a flow can't reach it); the state
  is checked by `ProgressViewModelTest` ("without any measurement it is the first day") and the
  empty state's previews

### Requirement: Photos in New measurement

New measurement SHALL offer Add photos, with a place for a Front, a Side and a Back photo, each taken with the camera
or chosen from the gallery without a permission. Save SHALL put them on the sheet's day, also without any numbers, next
to photos the day already has, and Undo SHALL take them back with the numbers. Discarding the sheet SHALL leave no
photo and no file. The sheet SHALL come back with what was in it when Android ends Peak while it is open.

#### Scenario: One visit logs weight and photos for a day

- **GIVEN** Progress with a weigh-in today, no photos, and two made-up pictures in the gallery
- **WHEN** the person opens New measurement, picks yesterday, types weight "94.6", chooses a picture for Front and
  another for Side, and taps Save
- **THEN** "Measurement saved" shows with Undo
- **AND** Photos has one photo under Front and one under Side, both with yesterday's date
- **VERIFY** flow `.maestro/progress/sheet-photos-day.yaml`

#### Scenario: Only photos

- **GIVEN** Progress without photos, and New measurement open with no numbers, where Save is off
- **WHEN** the person takes a photo for Back with the camera
- **THEN** the place shows it and Save is on
- **AND WHEN** they tap Save, "Photo added" shows, and Photos has it under Back with today's date
- **VERIFY** flow `.maestro/progress/sheet-photos-only.yaml`

#### Scenario: Undo takes back the numbers and the photos

- **GIVEN** a weigh-in of 94.1 kg today and no photos
- **WHEN** the person saves weight "94.6" with a Front photo and taps Undo
- **THEN** the weight is 94.1 kg again and Photos has none
- **VERIFY** flow `.maestro/progress/sheet-photos-undo.yaml`

#### Scenario: Removing a photo, and Cancel

- **GIVEN** New measurement with a Front photo chosen and no numbers
- **WHEN** the person taps it and Remove
- **THEN** the place is empty and Save is off
- **AND WHEN** they choose it again and tap Cancel, "Discard changes?" shows, and Keep editing leaves the photo there
- **AND WHEN** they tap Cancel and Discard, Photos has none, and New measurement opens with empty places
- **VERIFY** flow `.maestro/progress/sheet-photos-cancel.yaml`

#### Scenario: A second photo of the same side on one day

- **GIVEN** a Front photo on yesterday
- **WHEN** the person saves another Front photo on yesterday from New measurement
- **THEN** Photos shows both under Front, each with yesterday's date
- **VERIFY** flow `.maestro/progress/sheet-photos-second.yaml`

#### Scenario: A picture that can't be read, in New measurement

- **GIVEN** a damaged picture file in the gallery
- **WHEN** the person picks it for Front in New measurement
- **THEN** "Couldn’t open that photo. Try another one." shows under the places, and Front stays empty
- **VERIFY** flow `.maestro/progress/sheet-photos-cancel.yaml`

#### Scenario: Android closes Peak while the camera or the gallery is open from New measurement

- **GIVEN** New measurement on yesterday with weight "94.6" and a Front photo, the camera or the gallery opened for
  Side, and Android then ending Peak to free memory
- **WHEN** the person accepts or picks a photo
- **THEN** Peak opens on New measurement with yesterday, "94.6" and both photos, and Save stores them all
- **VERIFY** manual (Maestro can't end the app in the background: `adb shell am kill`, steps in the report); the saved
  state is checked by `ProgressViewModelTest` and `ProgressPhotosViewModelTest`
