# food

## ADDED Requirements

### Requirement: Picking a food for a meal

Opened from the meal editor, Add food SHALL offer the same search, barcodes and grams, and its button
SHALL add the food to the meal being edited instead of logging it.

#### Scenario: Add to meal goes back to the editor

- **GIVEN** the meal editor open with the name "Chicken lunch" typed
- **WHEN** the user taps Add food, picks chicken breast, types 200 g and taps "Add to meal"
- **THEN** the editor is back with the name still there, and the food with "200 g" and "1.8 P · 0.4 F"
- **VERIFY** flow `.maestro/nutrition/meals-create.yaml`
