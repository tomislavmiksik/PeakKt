# Spec delta: progress

## ADDED Requirements

### Requirement: Home's weight card opens Progress at the top

Tapping Home's weight card SHALL open the Progress tab scrolled to the top, so the weight
card's headline shows, keeping the chosen date and range. The bottom bar's Progress tab SHALL
come back where the person left it.

#### Scenario: The weight card brings Progress back to the top

- **GIVEN** Progress with About you's weigh-in of 94.1 kg today and Health Connect permissions
  denied, a weigh-in of 94.2 kg saved through New measurement, and Progress scrolled down to
  the tiles under the chart
- **WHEN** the person taps Home in the bottom bar, then Home's weight card
- **THEN** the Progress tab opens at the top, and the weight card's headline reads "94.2 kg"
- **VERIFY** flow `.maestro/progress/log-weight.yaml`

#### Scenario: The bottom bar keeps Progress where it was

- **GIVEN** Progress scrolled down to the Measurements card
- **WHEN** the person taps Home in the bottom bar, then Progress in the bottom bar
- **THEN** Progress still shows the Measurements card where it was
- **VERIFY** manual (Navigation's saved tab state, which this change doesn't touch: only Home's
  weight card asks for the scroll to the top)
