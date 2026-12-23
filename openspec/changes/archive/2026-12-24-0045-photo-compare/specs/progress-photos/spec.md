## ADDED Requirements

### Requirement: Comparing two photos

With two or more photos of an angle on this phone, Photos SHALL offer Compare first and latest. It SHALL
open the oldest and the newest photo of that angle side by side, with the change in weight and waist and
the time between them, and SHALL let the person choose other photos and swap the two.

#### Scenario: First and latest side by side

- **GIVEN** a Front photo from 56 days ago, one from yesterday, and one weigh-in, today
- **WHEN** the person taps Compare first and latest
- **THEN** the photo from 56 days ago is on the left and yesterday's on the right, each with its date, the
  time between them reads "7 weeks", and Weight and Waist read "–"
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
