# Spec delta: regimen

## MODIFIED Requirements

### Requirement: Block size

Each block size SHALL accept 1 to 100 g and SHALL be saved when the person leaves the field (the
keyboard's Done, another field, or Back) with a valid value. A value on the way to another, such
as the "2" of "25", SHALL NOT be saved.
The new sizes SHALL apply from today and SHALL NOT change past days or logged grams.

#### Scenario: A smaller protein block changes today's kcal

- **GIVEN** the regimen from onboarding (Training 4 / 5 / 5 at 25 / 30 / 10 g)
- **WHEN** the user changes Protein from 25 to 20 g on My regimen
- **THEN** the Training day card shows "~1580 kcal"
- **AND** on Nutrition today, after +1 on Protein, the estimate shows
  "92 / 1580 kcal · 20 g protein"
- **VERIFY** flow `.maestro/regimen/block-size.yaml`

#### Scenario: An empty or zero block size isn't saved

- **GIVEN** Protein at 25 g
- **WHEN** the user clears the field, then types 0
- **THEN** the field shows "Enter 1 to 100 g" each time
- **AND** after leaving My regimen and opening it again, Protein shows 25 g
- **VERIFY** flow `.maestro/regimen/block-size-invalid.yaml`
