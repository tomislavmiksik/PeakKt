## ADDED Requirements

### Requirement: Measurements and Photos tabs

Progress SHALL show Measurements and Photos as tabs across the width under its title, with a line under the
selected one. Tapping a tab or swiping sideways SHALL open the other page. A sideways drag that starts on the
weight chart SHALL read the chart and SHALL NOT change the tab. Each page SHALL keep its scroll position, and the
selected tab SHALL survive rotation and coming back from another screen.

#### Scenario: Tapping a tab opens its page

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today and no photos
- **WHEN** the person taps Photos
- **THEN** Photos is selected and Measurements isn't, "Progress photos" shows, and the date bar and New
  measurement are gone
- **AND WHEN** they tap Measurements, it is selected again with 94.1 kg, the date bar and New measurement
- **VERIFY** flow `.maestro/progress/tabs-tap.yaml`

#### Scenario: Swiping moves between the pages

- **GIVEN** Progress on Measurements with 94.1 kg
- **WHEN** the person swipes left on the page, starting outside the chart
- **THEN** Photos is selected and "Progress photos" shows
- **AND WHEN** they swipe left again, Photos stays
- **AND WHEN** they swipe right, Measurements is selected with 94.1 kg
- **VERIFY** flow `.maestro/progress/tabs-swipe.yaml`

#### Scenario: Dragging along the weight chart keeps the tab

- **GIVEN** Progress on Measurements with a weigh-in of 94.1 kg today
- **WHEN** the person drags left, then right, along the weight chart
- **THEN** the line above the chart reads "Today · 94.1 kg · average 94.1 kg", and Measurements stays selected
- **VERIFY** flow `.maestro/progress/tabs-chart-drag.yaml`

#### Scenario: The photo slider and Photos' angles don't fight with the swipe

- **GIVEN** two Front photos, and Compare open on Slider
- **WHEN** the person drags the slider left, then goes back
- **THEN** the slider moved, and Progress shows Photos with both photos
- **AND WHEN** they swipe right starting on Front, Side and Back, Measurements opens and the chosen angle stays
- **VERIFY** flow `.maestro/progress-photos/tabs-photo-slider.yaml`

#### Scenario: Home's weight card opens Measurements after Photos

- **GIVEN** Measurements scrolled down to its tiles, then Photos opened
- **WHEN** the person taps Home, then Home's weight card
- **THEN** Measurements is selected, at the top with "94.1 kg"
- **AND WHEN** they open Photos, tap Home and then Progress in the bottom bar, Photos is still selected
- **VERIFY** flow `.maestro/progress/tabs-home-weight-card.yaml`

#### Scenario: Each tab keeps its place

- **GIVEN** Measurements scrolled down to the Weight history button
- **WHEN** the person opens Photos and comes back, or opens Weight history and goes back
- **THEN** Measurements is still scrolled to that button
- **AND WHEN** they open Photos and turn the phone, Photos is still selected
- **VERIFY** flow `.maestro/progress/tabs-keep-place.yaml`

#### Scenario: TalkBack reads the tabs as tabs

- **GIVEN** TalkBack on, and Progress on Measurements
- **WHEN** the person moves to Measurements, then Photos
- **THEN** TalkBack says each is a tab, and that Measurements is selected
- **VERIFY** manual (Maestro has no TalkBack; the role and selected state are checked in the element tree)
