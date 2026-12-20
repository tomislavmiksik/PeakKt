# Design: 0018 Calorie engine and goal onboarding

Written against the recommended options in [proposal.md](proposal.md). Decisions 1, 2, 3, 4,
5, 7 and 9 change the parts marked with them.

## Engine (`core/domain/energy/`)

Pure Kotlin, no Android imports, so it runs in plain JVM tests.

```kotlin
data class EnergyInputs(
    val sex: Sex, val age: Int, val heightCm: Double, val weightKg: Double,
    val bodyFatPercent: Double?, val measuredRestingKcal: Int?,
    val activity: ActivityLevel, val goal: WeightGoal, val pace: GoalPace?,
)

data class EnergyResult(
    val restingKcal: Double,        // unrounded; shown rounded to 10
    val formula: RestingFormula,    // Measured, Cunningham, TenHaaf, MifflinStJeor
    val maintenanceKcal: Int,       // × activity, rounded to 10
    val targetKcal: Int,            // ± pace, rounded to 10, never below max(resting, 1,200) (D5)
    val raisedToFloor: Boolean,
    val rows: List<ExplanationRow>, // At rest → × activity → ± pace, for "Why this number?"
)

object EnergyCalculator {
    fun calculate(inputs: EnergyInputs, config: EnergyConfig = EnergyConfig.Default): EnergyResult
    fun allGoals(...): Map<WeightGoal, Map<GoalPace?, EnergyResult>> // the three cards at once
}
```

- `EnergyConfig` holds the factors (1.2 / 1.375 / 1.55 / 1.725), the pace deltas (±275,
  ±550), the rounding (10) and the floor rule, in one place (ticket's agent notes).
- Rounding: every step works on unrounded values and rounds once for display, so the sample
  case gives 1,983.5 → "1,980", 2,727.3 → 2,730, 2,177.3 → 2,180, 3,002.3 → 3,000 (the
  ticket's numbers). Half rounds up.
- `ExplanationRow` carries a kind (`Resting(formula)`, `Activity(level, factor)`,
  `Pace(goal, pace, delta)`, `Floor`) and the kcal; the screen turns kinds into strings, so
  the rows can't disagree with the target and stay translatable (English and Croatian).
- Unit tests (`EnergyCalculatorTest`): each equation against hand-worked values, the four
  activity levels, the five goal and pace combinations, the formula choice (sitting and on
  feet → Mifflin; training and very active → Ten Haaf; body fat → Cunningham, also when
  active; measured → used as is), the design's sample case, the floor case (female 60 y,
  155 cm, 50 kg, sitting: Lose → 1,200, raised), and every number the scenarios name.

Worked numbers used by the scenarios:

| Case | At rest | Maintain | Lose S / G | Gain G / S |
|---|---|---|---|---|
| Sample, On my feet (Mifflin) | 1,983.5 → 1,980 | 2,730 | 2,180 / 2,450 | 3,000 / 3,280 |
| Sample, Training (Ten Haaf) | 9,344.6 kJ = 2,233.4 → 2,230 | 3,460 | | |
| Sample + 21.8 % fat, On my feet (Cunningham) | 2,118.9 → 2,120 | 2,910 | | |
| Female 60, 155, 50, sitting (Mifflin) | 1,007.75 → 1,010 | 1,210 | 660 → 1,200 / 934 → 1,200 (floor) | |

## Stored data (Decision 7)

`user` gets nullable columns, `@AutoMigration(7, 8)` with the exported `8.json`:

| Column | Type | Meaning |
|---|---|---|
| `activityLevel` | TEXT (enum) | `SITTING`, `ON_FEET`, `TRAINING`, `VERY_ACTIVE` |
| `weightGoal` | TEXT (enum) | `LOSE`, `MAINTAIN`, `GAIN` |
| `weightGoalPace` | TEXT (enum) | `GENTLE`, `STANDARD`; null for Maintain |
| `goalKcal` | INTEGER | the engine's target when it was saved (shown in "From your goal") |
| `bodyFatPercent` | REAL | optional, from About you |

Sex, birth year and height go into the existing `gender`, `birthDate` (1 January of this
year − age) and `height`. The weight from About you is saved as a `measurement` WEIGHT row
for today when it was typed or changed; a value left as Health Connect gave it is not
saved again. `UserRepository.saveEnergyProfile(...)` writes it all in one transaction with
the blocks (the onboarding save already writes blocks and the finished flag).

`daily_target` gets a nullable `kcal` (Decision 2): copied from the day type's `calcKcal`
whenever a day's target is written from its day type (Nutrition's first look at a date, a
regimen save for today, a day type change). Nutrition and Home use it in Calories and macros,
and the blocks' kcal when it is null and in Blocks.

**Room version:** this change takes 8. Changes 0016 (Food) and 0017 (Progress) may also add
a version; whichever merges second rebases, renumbers its migration and schema to the next
free version, and re-exports the schema JSON.

## Screens and navigation

`OnboardingStep` becomes `Welcome, HealthConnect, AboutYou, Goal, Calculator`; the shared
progress header shows "Step n of 4". The existing `OnboardingViewModel` keeps one
`OnboardingState` with new `aboutYou` (drafts as strings, errors) and `goal` (goal, pace per
goal, sheet open) parts, saved in `SavedStateHandle` so rotation and process death keep them.
Navigation stays inside the onboarding route as today (Back moves `step` back).

- **About you** (`AboutYouStep.kt`): sex two-segment switch (shared), age, height, weight
  fields (numeric keyboard, unit suffix from `Units`), activity radio cards, body fat
  expander. Test IDs: `about-you-sex-male`, `about-you-sex-female`, `about-you-age`,
  `about-you-height`, `about-you-weight`, `about-you-composition-toggle`,
  `about-you-body-fat`, `about-you-<field>-error`, `about-you-<field>-from-hc`,
  `about-you-activity-sitting|on-feet|training|very-active`, `about-you-no-hc-note`,
  `about-you-next`.
- **Your goal** (`GoalStep.kt`): three selectable cards with `animateContentSize` (off when
  the system's animator scale is 0), the illustration as an `ImageVector` (placeholder
  paths), kcal, meaning line, pace chips, "Why this number?", floor notice (the muted
  notice component from TOM-120). Test IDs: `goal-card-lose|maintain|gain`,
  `goal-kcal-<goal>`, `goal-meaning`, `goal-pace-gentle|standard`, `goal-why`,
  `goal-floor-note`, `goal-continue`; sheet: `goal-why-title`, `goal-why-text`,
  `goal-why-row-<n>-label|value`, `goal-why-close` (`testTagsAsResourceId` inside the sheet).
- **Calculator**: new `onboarding-calc-from-goal` row with `onboarding-calc-from-goal-value`
  and `onboarding-calc-change`; calories start at the goal's kcal for both tabs (D3); the
  split is unchanged (D4).

Weight and body fat pre-fill: read once when About you opens, from Health Connect's latest
`WeightRecord` and `BodyFatRecord` (last 90 days) if the read permissions are granted, else
Peak's latest weigh-in. A failed read leaves the fields empty with the "type these in" note:
never an error on this screen, since onboarding must not block.

After the rebase onto 0017 (2026-12-20): when Peak is connected, About you first runs
`MeasurementRepository.sync()` (Progress's copy of Health Connect's weight and body fat into
Room), then takes the latest of each from Room by Progress's rule (`WeightTrend.latest`: the
latest timestamp wins, Health Connect on a tie). A failed sync or read leaves the fields empty.
A typed or changed weight is saved with `MeasurementRepository.saveToday`, so it reaches Health
Connect when Peak may write there, and Progress's sync handles it like any entry of Peak's
(Decision 10).

## Coordination with the parallel lanes

- **0017 Progress (Health Connect weight sync):** it will own reading and writing weigh-ins
  with Health Connect. This change needs one read of the latest weight and body fat. If
  0017 merges first, About you uses its repository; if this change merges first, the read
  lives in `HealthConnectRepository` with a unit test, and 0017 builds on it. The weight
  saved from About you is an ordinary local weigh-in that 0017's sync treats like any other
  (Decision 7).
- **0016 Food (real kcal per entry):** no overlap in code. Nutrition's "kcal to go" keeps
  using the day's target from the blocks (Decision 2); 0016 changes what "eaten" counts.
  Only the Room version can clash (above).

## Flows

The "sample person" in the scenarios is the design's: male, 25 years, 186 cm, 94.1 kg.

New helper `.maestro/_peak/about-you-sample.yaml` (Male, 25, 186, 94.1, On my feet) and
`.maestro/_peak/to-calculator.yaml` (Later, sample person, Maintain, Continue, calories set
to 1700). `start-on-home.yaml` and `start-on-nutrition.yaml` go through the two new steps;
the Nutrition helper still types 1700 and 1500, so Nutrition's and My regimen's scenarios
keep their numbers.
