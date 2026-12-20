# Spec delta: local-data

## ADDED Requirements

### Requirement: Answers from before the refinement

Activity levels and paces saved by change 0018 SHALL read as the new ones without a database
migration: "Training 3–5× a week" as Mostly sitting, "Very active" as Physical work, Gentle
as 0.25 kg a week and Standard as 0.5 kg a week. The saved goal kcal and blocks SHALL stay as
they are.

#### Scenario: A profile saved with the old answers reads as the new levels

- **GIVEN** a profile saved with activity "Training 3–5× a week", Lose weight on Standard and
  2,800 kcal
- **WHEN** the updated app reads it
- **THEN** the activity is Mostly sitting, the pace 0.5 kg a week and the goal kcal still
  2,800
- **AND** "Very active" reads as Physical work and Gentle as 0.25 kg a week
- **VERIFY** manual (unit test `EnergyConvertersTest`: flows can't install the older build
  mid-run)
