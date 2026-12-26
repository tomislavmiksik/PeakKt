## MODIFIED Requirements

### Requirement: Adding a photo

Add photo SHALL show which side the photo is for, Front, Side or Back, with the side the tab shows picked, and
SHALL let the person change it there. It SHALL offer Take photo, with the phone's camera app, and Choose from
gallery, with Android's photo picker, and SHALL ask for no permission. A photo that is saved SHALL appear in the
grid of its side, which the tab then shows, with "Photo added" and Undo. When it can't be saved, Peak SHALL say so and keep neither an entry nor a file.

#### Scenario: A gallery photo is added on the day it was taken

- **GIVEN** no photos, and a made-up picture in the gallery taken 56 days ago
- **WHEN** the person taps Add photo, Choose from gallery and picks it
- **THEN** the grid shows it with the day 56 days ago, and "Photo added" with Undo
- **AND** it is still there after Peak restarts
- **AND WHEN** the person adds a second one and taps Undo, only the first is left
- **VERIFY** flow `.maestro/progress-photos/photos-gallery.yaml`

#### Scenario: Taking a photo with the camera, and changing one's mind

- **GIVEN** no photos
- **WHEN** the person taps Add photo and Take photo, and leaves the camera without taking one
- **THEN** "Progress photos" still shows
- **AND WHEN** they take one and accept it, the grid shows it with today's date
- **VERIFY** flow `.maestro/progress-photos/photos-camera.yaml`

#### Scenario: A picture that can't be read

- **GIVEN** a damaged picture file in the gallery, and no photos
- **WHEN** the person picks it
- **THEN** "Couldn’t open that photo. Try another one." shows, and the tab still has no photos
- **VERIFY** flow `.maestro/progress-photos/photos-damaged.yaml`

#### Scenario: Android closes Peak while the camera is open

- **GIVEN** the camera opened from Add photo with Side and yesterday picked, and Android then ending Peak to free memory
- **WHEN** the person accepts the photo
- **THEN** Peak opens on Photos with the photo saved under Side, on yesterday
- **VERIFY** manual (Maestro can't end the app in the background: `adb shell am kill` while the camera is
  open, steps in the report); the saved state is checked by `ProgressPhotosViewModelTest`

#### Scenario: Android closes Peak while the gallery is open

- **GIVEN** the photo picker opened from Add photo with Back and yesterday picked, and Android then ending Peak to
  free memory
- **WHEN** the person picks a photo
- **THEN** Peak opens on Photos with the photo saved under Back, on yesterday
- **VERIFY** manual (Maestro can't end the app in the background: `adb shell am kill` while the picker is open,
  steps in the report); the saved state is checked by `ProgressPhotosViewModelTest`

#### Scenario: The first photo is a Side photo from the gallery

- **GIVEN** no photos
- **WHEN** the person taps Add photo, picks Side, then Choose from gallery and a picture
- **THEN** the tab shows Side with the photo, which is read out as "Side photo"
- **AND WHEN** they tap Add photo again, Side is picked
- **AND WHEN** they pick Back there and close the sheet, the tab still shows Side
- **VERIFY** flow `.maestro/progress-photos/photos-first-side.yaml`

#### Scenario: The first photo is a Back photo from the camera

- **GIVEN** no photos
- **WHEN** the person taps Add photo, picks Back, then Take photo, takes one and accepts it
- **THEN** the tab shows Back with the photo, and Front has none
- **VERIFY** flow `.maestro/progress-photos/photos-first-back.yaml`

## ADDED Requirements

### Requirement: The day of a new photo

Add photo SHALL show which day the photo is for: the day it was taken, until the person picks another in the calendar,
which has no future days. A picked day SHALL be kept whatever the photo's own date is.

#### Scenario: A gallery photo on a picked day

- **GIVEN** no photos, and a made-up picture in the gallery taken 56 days ago
- **WHEN** the person taps Add photo
- **THEN** the date reads "Day it was taken", and its calendar doesn't go past this month
- **AND WHEN** they pick yesterday, the date reads "Yesterday"
- **AND WHEN** they choose the picture from the gallery, the grid shows it with yesterday's date
- **AND WHEN** they tap Add photo again, the date reads "Day it was taken"
- **VERIFY** flow `.maestro/progress-photos/photos-pick-day.yaml`

#### Scenario: A camera photo on a picked day

- **GIVEN** no photos
- **WHEN** the person taps Add photo, picks yesterday, then Take photo, takes one and accepts it
- **THEN** the grid shows it with yesterday's date
- **VERIFY** flow `.maestro/progress-photos/photos-pick-day-camera.yaml`
