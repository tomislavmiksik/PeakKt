# Spec delta: regimen

## ADDED Requirements

### Requirement: My regimen in grams

In Calories and macros, My regimen's day type cards SHALL show each macro's target in grams
(blocks × block size) instead of blocks, with the same kcal. Block size SHALL stay, with a
note that day type targets are counted in blocks of these sizes.

#### Scenario: Day type cards show grams and the same kcal

- **GIVEN** onboarding finished with Training 4 / 5 / 5 blocks and Rest 4 / 4 / 4 at
  25 / 30 / 10 g per block (helper `.maestro/_peak/start-on-nutrition.yaml`), and Tracking
  set to Calories and macros (helper `.maestro/_peak/use-macros.yaml`)
- **WHEN** the user opens My regimen from the day chip's "Edit my regimen"
- **THEN** the Training day card shows "100 g P", "150 g C", "50 g F" and "~1670 kcal"
- **AND** the Rest day card shows "100 g P", "120 g C", "40 g F" and "~1430 kcal"
- **AND** Block size still shows Protein 25 g, Carbs 30 g and Fat 10 g, with "Day type
  targets are counted in blocks of these sizes."
- **VERIFY** flow `.maestro/regimen/overview-macros.yaml`
