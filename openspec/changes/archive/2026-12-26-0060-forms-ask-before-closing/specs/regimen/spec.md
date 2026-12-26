## MODIFIED Requirements

### Requirement: Editing a day type

Tapping a day type card SHALL open the Edit day type sheet with its name and protein, carb
and fat steppers, each with its grams, and the day's kcal. Save SHALL store the targets, which
apply from today. Training and Rest SHALL have no Delete and no name field.

#### Scenario: Raising Training's protein updates the card and today's target

- **GIVEN** the regimen from onboarding, on a Training day
- **WHEN** the user opens the Training day card, taps + on Protein and taps Save
- **THEN** the sheet showed "5" and "125 g" for Protein and "~1780 kcal" before Save
- **AND** the Training day card shows "5 P" and "~1780 kcal"
- **AND** Nutrition today's Protein shows "0 / 5"
- **AND** the Training sheet had no Delete button
- **VERIFY** flow `.maestro/regimen/edit-day-type.yaml`

#### Scenario: Cancel leaves the day type as it was

- **GIVEN** the Training day at 4 / 5 / 5
- **WHEN** the user opens its sheet, taps + on Protein, then Cancel and Discard
- **THEN** the card still shows "4 P" and "~1670 kcal"
- **VERIFY** flow `.maestro/regimen/edit-day-type.yaml`
