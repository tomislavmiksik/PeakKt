# Spec delta: local-data

## ADDED Requirements

### Requirement: Barcodes the person links are kept with their data

A barcode the person links to a food SHALL be stored in Peak's own database with that food,
backed up with their logs, and removed when the food is deleted. Updating Peak SHALL keep
every log, food and link.

#### Scenario: Updating from database version 9 keeps logs and adds barcode links

- **GIVEN** a database at version 9 with the food "Skyr" and 150 g of it logged today
- **WHEN** the app opens it with database version 10
- **THEN** "Skyr" and its entry keep their grams and kcal, and a barcode can be linked to
  "Skyr" and found again
- **VERIFY** manual (checked by the instrumented test `MigrationTest`: Maestro can't install
  an older build mid-flow)
