## MODIFIED Requirements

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

## ADDED Requirements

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
