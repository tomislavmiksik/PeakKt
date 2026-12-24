## MODIFIED Requirements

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
