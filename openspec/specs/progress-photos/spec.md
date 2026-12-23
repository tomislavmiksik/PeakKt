# progress-photos Specification

## Purpose

Progress photos on the Progress tab: taking or choosing them, looking at them by angle and month, and
keeping them private on the phone.

## Requirements

### Requirement: Photos tab

Progress SHALL have the tabs Measurements and Photos. Photos SHALL show the photos of the chosen angle
(Front, Side or Back) in a grid by month, newest first, each with its day. With no photos at all it SHALL
show "Progress photos" with Take first photo and Choose from gallery.

#### Scenario: Without photos the tab offers the camera and the gallery

- **GIVEN** a fresh install after onboarding, so no photos
- **WHEN** the person opens Progress and taps Photos
- **THEN** "Progress photos" shows with Take first photo and Choose from gallery, and the text says
  photos stay in Peak on this phone
- **AND WHEN** they tap Measurements, the weight card shows again
- **VERIFY** flow `.maestro/progress-photos/photos-empty.yaml`

#### Scenario: Each angle has its own photos

- **GIVEN** one Front photo
- **WHEN** the person taps Side
- **THEN** "No photos from this angle yet." shows and the Front photo doesn't
- **AND WHEN** they add a photo there and tap Front, only the first photo shows
- **VERIFY** flow `.maestro/progress-photos/photos-angles.yaml`

#### Scenario: A list that can't be read is not "no photos"

- **GIVEN** Peak can't read its list of photos
- **WHEN** the person opens Photos
- **THEN** "Couldn’t load your photos" shows with Retry, not "Progress photos"
- **VERIFY** manual (a flow can't break the database); checked by `ProgressPhotosViewModelTest` and the
  error preview

### Requirement: Adding a photo

Add photo SHALL offer Take photo, with the phone's camera app, and Choose from gallery, with Android's
photo picker, and SHALL ask for no permission. A photo that is saved SHALL appear in the grid with "Photo
added" and Undo. When it can't be saved, Peak SHALL say so and keep neither an entry nor a file.

#### Scenario: A gallery photo is added on the day it was taken

- **GIVEN** no photos, and a made-up picture in the gallery taken 56 days ago
- **WHEN** the person taps Choose from gallery and picks it
- **THEN** the grid shows it with the day 56 days ago, and "Photo added" with Undo
- **AND** it is still there after Peak restarts
- **AND WHEN** the person adds a second one and taps Undo, only the first is left
- **VERIFY** flow `.maestro/progress-photos/photos-gallery.yaml`

#### Scenario: Taking a photo with the camera, and changing one's mind

- **GIVEN** no photos
- **WHEN** the person taps Take first photo and leaves the camera without taking one
- **THEN** "Progress photos" still shows
- **AND WHEN** they take one and accept it, the grid shows it with today's date
- **VERIFY** flow `.maestro/progress-photos/photos-camera.yaml`

#### Scenario: A picture that can't be read

- **GIVEN** a damaged picture file in the gallery, and no photos
- **WHEN** the person picks it
- **THEN** "Couldn’t open that photo. Try another one." shows, and the tab still has no photos
- **VERIFY** flow `.maestro/progress-photos/photos-damaged.yaml`

#### Scenario: Android closes Peak while the camera is open

- **GIVEN** the camera opened from Photos on Side, and Android then ending Peak to free memory
- **WHEN** the person accepts the photo
- **THEN** Peak opens on Photos with the photo saved under Side
- **VERIFY** manual (Maestro can't end the app in the background: `adb shell am kill` while the camera is
  open, steps in the report); the saved state is checked by `ProgressPhotosViewModelTest`

### Requirement: One photo

Tapping a photo SHALL open it large with its date, a way to change the date, and Delete photo, which asks
first. Deleting SHALL remove the entry and the file.

#### Scenario: Changing a photo's date and deleting it

- **GIVEN** a Front photo from 56 days ago
- **WHEN** the person opens it, taps its date and picks Today in the calendar
- **THEN** the grid shows it with today's date
- **AND WHEN** they open it, tap Delete photo and confirm, "Progress photos" shows again
- **VERIFY** flow `.maestro/progress-photos/photos-date-delete.yaml`

### Requirement: Photos stay private

Peak SHALL keep photos only in its private storage, without the location and camera data they came with,
turned the right way up. Photo files SHALL NOT be part of Android's cloud backup. A photo whose file is
missing SHALL be shown as "Not on this phone" and SHALL still be deletable.

#### Scenario: Location and camera data are removed, the orientation is applied

- **GIVEN** a picture with GPS coordinates that its camera data says to turn by 90 degrees
- **WHEN** Peak saves it
- **THEN** the saved file has no GPS coordinates or camera data, is turned the right way up, and is at
  most 2048 pixels on its longer side
- **VERIFY** manual (a flow can't read Peak's private files); checked on the emulator by the instrumented
  test `PhotoFilesTest`

#### Scenario: Restored from a backup without the photo files

- **GIVEN** Peak's database restored by Android, with a photo's entry but not its file
- **WHEN** the person opens Photos
- **THEN** its tile reads "Not on this phone", opening it explains why, and Delete photo removes it
- **VERIFY** manual (a flow can't delete Peak's private file: `adb shell run-as` on the dev build, steps
  in the report); checked by `ProgressPhotoRepositoryImplTest` and the previews
