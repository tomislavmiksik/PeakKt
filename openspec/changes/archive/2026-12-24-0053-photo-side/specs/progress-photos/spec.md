## MODIFIED Requirements

### Requirement: Photos tab

Progress SHALL have the tabs Measurements and Photos. Photos SHALL show the photos of the chosen angle
(Front, Side or Back) in a grid by month, newest first, each with its day. With no photos at all it SHALL
show "Progress photos" with Add photo.

#### Scenario: Without photos the tab offers the camera and the gallery

- **GIVEN** a fresh install after onboarding, so no photos
- **WHEN** the person opens Progress and taps Photos
- **THEN** "Progress photos" shows with Add photo, and the text says photos stay in Peak on this phone
- **AND WHEN** they tap Add photo, the sheet offers Front (picked), Side and Back, Take photo and Choose from
  gallery
- **AND WHEN** they close it and tap Measurements, the weight card shows again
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

- **GIVEN** the camera opened from Add photo with Side picked, and Android then ending Peak to free memory
- **WHEN** the person accepts the photo
- **THEN** Peak opens on Photos with the photo saved under Side
- **VERIFY** manual (Maestro can't end the app in the background: `adb shell am kill` while the camera is
  open, steps in the report); the saved state is checked by `ProgressPhotosViewModelTest`

#### Scenario: Android closes Peak while the gallery is open

- **GIVEN** the photo picker opened from Add photo with Back picked, and Android then ending Peak to free memory
- **WHEN** the person picks a photo
- **THEN** Peak opens on Photos with the photo saved under Back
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

### Requirement: One photo

Tapping a photo SHALL open it large with its date, a way to change the date, its side, and Delete photo,
which asks first. Picking another side SHALL move the photo there, and the tab SHALL show that side with the photo
outlined and in view. Deleting SHALL remove the entry and the file.

#### Scenario: Changing a photo's date and deleting it

- **GIVEN** a Front photo from 56 days ago
- **WHEN** the person opens it, taps its date and picks Today in the calendar
- **THEN** the grid shows it with today's date
- **AND WHEN** they open it, tap Delete photo and confirm, "Progress photos" shows again
- **VERIFY** flow `.maestro/progress-photos/photos-date-delete.yaml`

#### Scenario: Moving a photo to another side

- **GIVEN** two Front photos, from 56 days ago and yesterday
- **WHEN** the person opens the one from 56 days ago, where Front is picked, and taps Side
- **THEN** Side is picked and the photo is read out as "Side photo"
- **AND WHEN** they close it, the tab shows Side with that photo, and Front has only yesterday's, without Compare
- **AND WHEN** they move yesterday's to Side too, Compare first and latest shows there and opens both as Side photos
- **AND** both are still under Side after Peak restarts
- **VERIFY** flow `.maestro/progress-photos/photos-move-side.yaml`
