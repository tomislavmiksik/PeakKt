# progress-photos Specification

## Purpose

Progress photos on the Progress tab: taking or choosing them, looking at them by angle and month, and
keeping them private on the phone.

## Requirements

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

### Requirement: One photo

Tapping a photo SHALL open it large with its date, a way to change the date, its side, and Delete photo,
which asks first. Picking another side SHALL move the photo there, and the tab SHALL show that side with the photo
outlined and in view. Deleting SHALL remove the entry and the file. When the date and Delete photo
don't fit on one line, Delete photo SHALL go under the date, and the date SHALL NOT break inside a word or a number.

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

#### Scenario: The date in a large font

- **GIVEN** Peak in Croatian, font size 2.0 and a photo
- **WHEN** the person opens it
- **THEN** the date reads whole, as "24. pro 2026.", and Izbriši fotografiju is under it
- **VERIFY** manual (a flow can't change the font size); the photo sheet's previews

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

### Requirement: Comparing two photos

With two or more photos of an angle on this phone, Photos SHALL offer Compare first and latest. It SHALL
open the oldest and the newest photo of that angle side by side, with the change in weight and waist and
the time between them, and SHALL let the person choose other photos and swap the two.

#### Scenario: First and latest side by side

- **GIVEN** a Front photo from 56 days ago, one from yesterday, and one weigh-in, today
- **WHEN** the person taps Compare first and latest
- **THEN** the photo from 56 days ago is on the left and yesterday's on the right, each with its date, the
  time between them reads "7 weeks", and Weight and Waist read "–"
- **AND** under them it says that there is no weigh-in within 7 days of the day 56 days ago, and no waist measurement
  within 14 days of either day
- **AND WHEN** they tap Swap, the two change sides and the time stays "7 weeks"
- **VERIFY** flow `.maestro/progress-photos/compare-side-by-side.yaml`

#### Scenario: One photo has nothing to compare with

- **GIVEN** one Front photo
- **WHEN** the person looks at Front
- **THEN** Compare first and latest doesn't show
- **AND WHEN** they add a second Front photo, it does
- **AND WHEN** they open it and tap Side, "Add two photos from this angle to compare them." shows
- **VERIFY** flow `.maestro/progress-photos/compare-needs-two.yaml`

#### Scenario: Choosing another photo

- **GIVEN** three Front photos, from 56 days ago, yesterday and today, on Compare
- **WHEN** the person taps the right photo's date and picks yesterday's
- **THEN** yesterday's photo is on the right, and the first one is still on the left
- **VERIFY** flow `.maestro/progress-photos/compare-choose.yaml`

#### Scenario: The change between the two days

- **GIVEN** a weekly average of 97.3 kg and a waist of 102 cm on the older photo's day, and 94.1 kg and
  98 cm on the newer one's
- **WHEN** the person compares the two
- **THEN** Weight reads "−3.2 kg" and Waist "−4.0 cm", whichever side each photo is on
- **VERIFY** manual (a flow can't put measurements on past days next to photos in reasonable time); checked
  by `PhotoComparisonTest`

### Requirement: Slider comparison

Compare SHALL have a toggle between Side by side and Slider. Slider SHALL show both photos in the same
frame with a handle; left of the handle is the first photo, right of it the latest. It SHALL also be
possible to move it without dragging, by tapping, with TalkBack and with the arrow keys.

#### Scenario: Dragging the slider wipes from one photo to the other

- **GIVEN** Compare with a photo from 56 days ago and yesterday's
- **WHEN** the person taps Slider
- **THEN** the handle is in the middle, and the slider says the first photo shows on 50 %
- **AND WHEN** they drag the handle to the right, the first photo's share grows, and to the left, it
  shrinks
- **AND WHEN** they tap Side by side, the two photos are next to each other again
- **VERIFY** flow `.maestro/progress-photos/compare-slider.yaml`

#### Scenario: Moving the slider with TalkBack or a keyboard

- **GIVEN** the slider at 50 %
- **WHEN** the person moves it with TalkBack's adjust gesture, or with an arrow key
- **THEN** it moves by 5 % and the new share is read out
- **VERIFY** manual (Maestro has no TalkBack); the element's accessibility actions are checked on the
  emulator by the instrumented test `PhotoSliderAccessibilityTest`, the arrow keys by hand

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

### Requirement: The day of an opened photo

An opened photo SHALL show what was measured on its day, in the person's units, and the day's other photos, each with
its side. Tapping another photo SHALL open it in the same sheet. When that day has no weight, it SHALL show the nearest
weigh-in at most 7 days before or after, from any source, the earlier of two as near, with its day and the word
"Approximate". Without measurements that day and without such a weigh-in it SHALL say so.

#### Scenario: An opened photo shows its day

- **GIVEN** a weight of 94.6 kg, a waist of 98.5 cm, a Front and a Side photo on yesterday, and 94.1 kg today
- **WHEN** the person opens the Front photo
- **THEN** On this day reads Weight "94.6 kg" and Waist "98.5 cm", and shows the Side photo
- **AND WHEN** they tap the Side photo, it opens large, with the same values and the Front photo
- **VERIFY** flow `.maestro/progress-photos/photo-day.yaml`

#### Scenario: Changing the date changes the day

- **GIVEN** the Side photo of yesterday opened, with yesterday's 94.6 kg and a Front photo
- **WHEN** the person changes its date to today
- **THEN** On this day reads Weight "94.1 kg", without a waist and without other photos
- **VERIFY** flow `.maestro/progress-photos/photo-day.yaml`

#### Scenario: A day without measurements

- **GIVEN** a photo from 56 days ago, no measurements that day, and the only weigh-in today
- **WHEN** the person opens it
- **THEN** On this day reads "No measurements on this day.", without a weight
- **VERIFY** flow `.maestro/progress-photos/photo-day-nothing.yaml`

#### Scenario: The nearest weight

- **GIVEN** a weigh-in of 94.1 kg today and a photo on yesterday, which has no measurements
- **WHEN** the person opens the photo
- **THEN** On this day reads Weight "≈ 94.1 kg" and under it "Approximate, from" with today's date
- **AND WHEN** they log 94.6 kg on yesterday and open the photo again, it reads "94.6 kg" without that line
- **VERIFY** flow `.maestro/progress-photos/photo-day-nearest.yaml`

#### Scenario: A weight from another app

- **GIVEN** Health Connect allowed, and a weight of 93.2 kg that another app wrote there for yesterday
- **WHEN** the person opens a photo of yesterday
- **THEN** On this day reads Weight "93.2 kg"
- **VERIFY** flow `.maestro/health-details/photo-day-weight.yaml`

### Requirement: What the change between two photos rests on

Compare's weight on a photo's day SHALL be the average of the 7 days up to it, else the nearest weigh-in at most 7 days
before or after; Compare SHALL then say that the change is approximate and which weigh-in it uses. The waist SHALL be the
nearest entry at most 14 days before or after. Without one, Compare SHALL say which photo's day has none near it. The same
entry behind both photos SHALL give no change.

#### Scenario: An approximate weight change

- **GIVEN** Front photos from 56 days ago and yesterday, and weigh-ins of 97.0 kg 55 days ago and 94.1 kg today
- **WHEN** the person taps Compare first and latest
- **THEN** Weight reads "≈ −2.9 kg"
- **AND** under it "The weight change is approximate." shows, with the day of the weigh-in used for each photo
- **VERIFY** flow `.maestro/progress-photos/compare-approximate.yaml`

#### Scenario: The same weigh-in for both photos

- **GIVEN** photos on October 6 and October 10, and one weigh-in, on October 8
- **WHEN** the person compares them
- **THEN** Weight reads "–" and "The same weigh-in counts for both photos." shows
- **VERIFY** manual (needs a second gallery picture near the first); checked by `PhotoComparisonTest`

#### Scenario: Compare in a large font and in Croatian

- **GIVEN** Peak in Croatian, font size 2.0, and an approximate weight change without a waist
- **WHEN** the person looks under the photos
- **THEN** the lines under the tiles read whole, and no word is broken
- **VERIFY** manual (a flow can't change the font size); looked at on the emulator
