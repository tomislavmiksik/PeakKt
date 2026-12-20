# Tasks: 0018 Calorie engine and goal onboarding

Decisions agreed 2026-12-19 (D2 (c) mode-dependent target, D5 floor max(rest, 1,200); the
rest as recommended). Groups follow the commit order.

## 1. Engine, data and logic

- [x] 1.1 `core/domain/energy/`: `EnergyInputs`, `EnergyResult`, `EnergyConfig`, `ExplanationRow`, `EnergyCalculator` (D5, D9); `EnergyCalculatorTest` covers every equation, the 4 activity levels, the 5 goal and pace combinations, the formula choice, the sample case, the floor case and every number in the scenarios (design.md table)
- [x] 1.2 (D7) `user` columns `activityLevel`, `weightGoal`, `weightGoalPace`, `goalKcal`, `bodyFatPercent`; (D2) `daily_target.kcal`; `@AutoMigration(7, 8)`, exported `8.json`, `MigrationTest` case for the local-data scenario
- [x] 1.3 `UserRepository.saveEnergyProfile` (sex, birth year from age, height, activity, goal, pace, goal kcal, body fat) and the About you weigh-in; latest weight and body fat for the pre-fill (Health Connect if granted, else Peak; coordinate with 0017, design.md); unit tests
- [x] 1.3b (D2) Day targets carry the day type's saved kcal (`calcKcal` → `daily_target.kcal`) wherever a target is written; Nutrition and Home use it in Calories and macros, the blocks' kcal in Blocks; unit tests in `NutritionRepositoryImplTest`, `NutritionTodayViewModelTest`, `HomeModelsTest`
- [x] 1.4 `OnboardingViewModel`: steps AboutYou and Goal, drafts and validation (16–100 y, 120–230 cm, 35–300 kg, 3–60 %), goal and pace per goal, calculator starting at the goal's kcal for both day types (D3), Change, Back keeping answers, `SavedStateHandle`; save stores profile and blocks; unit tests in `OnboardingViewModelTest` and `AboutYouValidationTest`

## 2. Screens

- [x] 2.1 Step header "Step n of 4" on all four steps; Health Connect step's Connect and Later go to About you
- [x] 2.2 About you step: fields, activity cards, body fat expander, "From Health Connect" notes, no-access note, errors; strings in `values` and `values-hr`; previews for filled from Health Connect, empty, invalid, body fat open, 130% text, light and dark
- [x] 2.3 Your goal step: cards with `animateContentSize` (off with animations off), placeholder illustrations, pace chips, floor notice, "Why this number?" sheet; strings in both languages; previews for nothing picked, Lose, Maintain, Gain, the sheet, the floor notice, light and dark, font scale
- [x] 2.4 Calculator: "From your goal" row with Change; previews updated; test IDs from design.md, with `testTagsAsResourceId` inside the sheet

## 3. Flows

- [x] 3.1 Helpers `.maestro/_peak/about-you-sample.yaml` and `to-calculator.yaml`; update `start-on-home.yaml` and `start-on-nutrition.yaml` for the two new steps (same targets), in their own commit saying why
- [x] 3.2 Update the existing onboarding flows for four steps (`welcome-to-step-one`, `health-connect-allow|deny|later|missing`, `calculator-*`, `back-between-steps`), in their own commit saying why; no assertion dropped
- [x] 3.3 New flows `about-you-empty.yaml`, `about-you-invalid.yaml`, `goal-sample.yaml`, `goal-why.yaml`, `goal-floor.yaml`
- [x] 3.4 New flows `calculator-from-goal.yaml`, `save-from-goal.yaml`, `back-keeps-answers.yaml`; each new flow fails without the change
- [x] 3.5 (D2) Update `macros-first-day`, `macros-log`, `home-card-macros` for the saved 1700 kcal, in their own commit saying why; new `.maestro/nutrition/macros-goal-target.yaml`

## 4. Changelog, checks and verification

- [x] 4.1 (D1) AGENTS.md: record that change 0018 carries TOM-121 with TOM-122, TOM-123 and TOM-124
- [x] 4.2 Add lines to CHANGELOG.md under Unreleased, for the people who use the app, ending with TOM-121 (and TOM-122, TOM-123, TOM-124)
- [x] 4.3 `./gradlew testDevDebugUnitTest detekt lintDevDebug` and the instrumented `MigrationTest` pass (JDK 21); `./gradlew --stop` afterwards
- [x] 4.4 Verify on Android with the verify-change skill (`prodRelease` on emulator-5554 under the shared lock, `APP_ID=dev.coralforge.peak`); `no-health-connect` flow per AGENTS.md if emulator-5556 is free, else listed as not run; link the report under Notes

## Workflow follow-up

- Once every task is ticked and the report is linked, archive the change before opening the pull request (implement-change skill).
- The pull request lists the commits by part as a reading guide (implement-change skill).

## Notes

- 2026-12-19: Drafted from TOM-121, TOM-122, TOM-123 and TOM-124 and the canvas's "Onboarding · About you" and "Onboarding · Your goal" boards (read through the artifact tools). Every kcal value in the scenarios is worked out in design.md's table; the unit tests check the same values.
- 2026-12-19: Room version 8 is claimed here; 0016 (Food) and 0017 (Progress) are in flight. Whichever merges second renumbers.
- 2026-12-19: About you's pre-fill scenario is manual until flows can seed Health Connect (AGENTS.md open item).
- 2026-12-19: 1.3b's tests went into `NutritionTodayViewModelTest` (real repository over the in-memory tables) and `HomeViewModelTest` (the card in both modes) rather than `NutritionRepositoryImplTest` and `HomeModelsTest`. Typed weights go to Peak's weigh-ins; writing them to Health Connect is the Progress change's sync (0017).
- 2026-12-19: First flow run: the radio cards and pace chips report `checked`, not `selected`, to Maestro (Compose maps Role.RadioButton that way); the body fat toggle's test ID was renamed `about-you-composition-toggle` so it no longer starts with the field's ID; in Calories and macros My regimen shows grams ("175 g P").

- 2026-12-20: Verified on emulator-5554 on the final commits: 69 of 69 flows and MigrationTest 5 of 5 pass. `health-connect-missing` on emulator-5556 not run (no other emulators, Tomislav); open. Report: `.agents/runs/0018-calorie-engine-goal/report.md`. Profile's flows and the profile spec delta follow About you's saved height and weigh-in.
- 2026-12-20 (after rebase onto 0017): pre-fill syncs, then reads Room by Progress's rule; the typed weight goes through `saveToday`. Decision 10: Progress opens on About you's weigh-in. 77 of 77 flows and MigrationTest 5 of 5 on 98c75b7; report section "After rebase".
