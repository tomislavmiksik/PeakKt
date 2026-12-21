# Design: 0022 Calorie targets refined

Builds on change 0018's engine (`core/domain/energy/EnergyCalculator.kt`) and onboarding steps.

## Engine

- `ActivityLevel { SITTING, ON_FEET, PHYSICAL_WORK }`; factors 1.2 / 1.375 / 1.5 in
  `EnergyConfig.activityFactors`.
- `GoalPace { KG_0_25, KG_0_5, KG_0_75, KG_1 }` with `kcalPerDay` 275 / 550 / 825 / 1,100 in
  `EnergyConfig.paceKcal`; `defaultPace`: Lose `KG_0_5`, Gain `KG_0_25`.
- `RestingFormula { MEASURED, CUNNINGHAM, MIFFLIN_ST_JEOR }`: `TEN_HAAF`, `tenHaaf()` and
  `EnergyConfig.athleteLevels` go, with the Ten Haaf strings.
- Floor: `max(raw, minimumKcal)`; `ExplanationRow.Floor` only when raised to 1,200.
- Own number: `EnergyCalculator.withOwnTarget(result, ownKcal)` (or the ViewModel) gives the
  target `max(ownKcal, 1,200)` and `raisedToFloor` when it was lower; the estimate's rows
  stay for "Why this number?".

Worked numbers (rounded to 10, half up):

| Case | At rest | Maintain | Lose 0.25 / 0.5 / 0.75 / 1 | Gain 0.25 / 0.5 / 0.75 / 1 |
|---|---|---|---|---|
| Sample (M 25, 186, 94.1), On my feet | 1,983.5 → 1,980 | 2,730 | 2,450 / 2,180 / 1,900 / 1,630 | 3,000 / 3,280 / 3,550 / 3,830 |
| Sample, Mostly sitting | 1,980 | 2,380 | 2,110 / 1,830 / 1,560 / 1,280 | |
| Sample, Physical work | 1,980 | 2,980 | | |
| Sample + 21.8 % fat, On my feet (Cunningham) | 2,118.9 → 2,120 | 2,910 | | |
| Tomislav (M 30, 178, 94), Mostly sitting | 1,907.5 → 1,910 | 2,290 | 2,010 / 1,740 / 1,460 / 1,190 → 1,200 (floor) | |
| Female 60, 155, 50, Mostly sitting | 1,007.75 → 1,010 | 1,210 | 1,200 (floor) at every pace | |

## Stored data

No Room migration. `EnergyConverters` reads by name with a fallback for 0018's names:
`TRAINING` → `SITTING`, `VERY_ACTIVE` → `PHYSICAL_WORK`, `GENTLE` → `KG_0_25`, `STANDARD` →
`KG_0_5` (Decision 1). `OnboardingSavedState` uses the same parsing. The own number is saved as
`goalKcal`; the pace saved is the one last picked for the goal.

## Screens

- About you: question "How active is your day, outside training?", three cards; test IDs
  `about-you-activity-sitting|on-feet|physical-work`.
- Your goal: label "Per week" and four chips "0.25 kg" … "1 kg" in a row (they wrap at large
  font scales; `FlowRow` if needed), test IDs `goal-pace-250|500|750|1000`. New meaning
  strings for 0.75 and 1 kg. Floor notice text without "energy at rest".
- Your own number, in the picked card under "Why this number?": `goal-own-toggle` ("Set my own
  number"), `goal-own-kcal` (number field, suffix kcal), `goal-own-kcal-error`,
  `goal-own-reset` ("Use Peak's estimate"). The card's `goal-kcal-<goal>` shows the own number
  without "~" and `goal-meaning` "Your own number. Peak's estimate: ~2,180.".
- Calculator: `onboarding-calc-from-goal-value` "Lose weight · 0.5 kg a week · ~2,180 kcal" or
  "Lose weight · Your own number · 1,800 kcal".
- `OnboardingState.goal` gets `ownKcal: String?` (null = off), saved in `SavedStateHandle`.
  Picking the own number or going back to the estimate resets the calculator's calories, as
  changing the goal does.

## Flows

Updated for the new IDs and texts (own commit, saying why): `goal-sample`, `goal-why`,
`goal-floor`, `back-keeps-answers`, `calculator-from-goal`, `about-you-empty`, and the helper
`about-you-sample.yaml`'s comment (ACTIVITY values). New: `goal-sitting`, `goal-own-number`,
`goal-own-number-limits`.
