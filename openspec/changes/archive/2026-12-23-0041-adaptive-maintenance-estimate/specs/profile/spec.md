## ADDED Requirements

### Requirement: Maintenance measured from the food log and weigh-ins

Your goal opened from Profile SHALL work out maintenance from the logged kcal and the change in the
7-day average weight, blended with the formula: 20% measured at 14 counted days, up to 80% at 28.
Today, the first 7 days of a new target and days with implausibly little food SHALL not count, and
less than 80% of days logged or too few weigh-ins SHALL leave the formula. "Why this number?" SHALL
say which is in use. Nothing SHALL change without Save, and an own number SHALL win over it.

#### Scenario: Without a food log, the number comes from the formula

- **GIVEN** the sample person (25 years, 186 cm, 94.1 kg, On my feet) with Lose weight at 0.5 kg a week
  and nothing logged
- **WHEN** they open Goal and pace and tap "Why this number?"
- **THEN** the sheet "Why ~2,180 kcal?" says "This number comes from the formula."
- **VERIFY** flow `.maestro/profile/measured-gaps.yaml`

#### Scenario: Four counted weeks are mostly measured

- **GIVEN** the sample person, 2,000 kcal logged on each of the last 35 days, and a weight falling 0.5 kg
  a week to 94.1 kg
- **WHEN** they open Goal and pace
- **THEN** Maintain shows "~2,590" and Lose weight at 0.5 kg "~2,040"
- **AND** "Why this number?" says "Mostly measured from 28 days of your food log and weigh-ins, partly
  from the formula." and shows "× 1.375 · On my feet" "2,730 kcal", "With your food log and weigh-ins"
  "2,590 kcal" and "− 550 · 0.5 kg a week" "2,040 kcal"
- **VERIFY** flow `.maestro/profile/measured-four-weeks.yaml`

#### Scenario: Nothing changes without Save, and the number stays after it

- **GIVEN** the four counted weeks above, with the goal saved at 2,180 kcal
- **WHEN** the person goes back from Your goal without Save
- **THEN** Goal and pace still shows "~2,180 kcal"
- **AND** after Save and Update blocks it shows "~2,040 kcal", and Your goal opened again still
  suggests "~2,040"
- **VERIFY** flow `.maestro/profile/measured-four-weeks.yaml`

#### Scenario: Two counted weeks are mostly the formula

- **GIVEN** the sample person, 2,000 kcal logged on each of the last 21 days, and 0.3 kg lost between the
  last two weeks
- **WHEN** they open Goal and pace and tap "Why this number?"
- **THEN** the sheet "Why ~2,100 kcal?" says "Mostly from the formula, partly measured from 14 days of
  your food log and weigh-ins." and shows "With your food log and weigh-ins" "2,650 kcal"
- **VERIFY** flow `.maestro/profile/measured-two-weeks.yaml`

#### Scenario: Gaps in the food log leave the formula

- **GIVEN** the four weeks above, but every third day has only a breakfast of 300 kcal
- **WHEN** the person opens Goal and pace and taps "Why this number?"
- **THEN** the sheet "Why ~2,180 kcal?" says "This number comes from the formula."
- **VERIFY** flow `.maestro/profile/measured-gaps.yaml`

#### Scenario: An own number wins over the measured one

- **GIVEN** the four counted weeks above, and an own number of 1,800 kcal saved on Your goal
- **WHEN** the person opens Goal and pace again
- **THEN** it shows "1,800" and "Your own number. Peak's estimate: ~2,040."
- **VERIFY** flow `.maestro/profile/measured-own-number.yaml`
