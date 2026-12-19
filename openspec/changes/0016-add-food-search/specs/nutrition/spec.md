# Spec delta: nutrition

## ADDED Requirements

### Requirement: Logged today lists foods

Logged today SHALL list each food added today on its own row, ordered by time with the
"Added with buttons" row, showing the food's name, grams, time and its blocks or grams by
the Tracking choice. Each food row SHALL have a Remove button that removes the entry and
offers Undo.

#### Scenario: A food row can be removed and brought back

- **GIVEN** a Training day in Blocks with 222 g of "Chicken breast, raw" added (Protein
  "2 / 4")
- **WHEN** the user taps Remove on its row in Logged today
- **THEN** the row is gone, Protein shows "0 / 4", and the snackbar says "Removed: Chicken
  breast, raw"
- **AND** Undo brings the row back with "222 g" and Protein "2 / 4"
- **VERIFY** flow `.maestro/food/remove-food.yaml`
