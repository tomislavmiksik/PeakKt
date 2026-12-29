# Spec delta: onboarding

## ADDED Requirements

### Requirement: Mountains on Your goal

The picked card on Your goal SHALL show a mountain with a trail and a flag, drawn in the style and theme colours of Home's
mountain: Lose winds down into the valley, Maintain runs level along a ridge, and Gain climbs to the summit. The picture
SHALL have a text alternative, and SHALL NOT stand for real progress.

#### Scenario: Each goal has its own mountain

- **GIVEN** Your goal for the sample person
- **WHEN** the person picks Lose weight, then Maintain, then Gain weight
- **THEN** the picked card's picture is described as "A trail winding gently down a hillside", then "A trail running level
  along a ridge", then "A trail climbing up to a summit flag", and the other two cards have none
- **VERIFY** flow `.maestro/onboarding/goal-mountains.yaml`

#### Scenario: The mountains follow the theme

- **GIVEN** the phone in dark theme
- **WHEN** the person picks each goal
- **THEN** mountain, trail and flag stay easy to tell apart, in dark theme's muted colours
- **VERIFY** manual (colours and shapes are judged by eye, from screenshots in light and dark)
