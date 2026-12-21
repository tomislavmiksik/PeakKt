# Tasks: 0022 Calorie targets refined

Groups follow the commit order.

## 1. Engine, data and logic

- [x] 1.1 `EnergyCalculator`/`EnergyConfig`: three activity levels (1.2 / 1.375 / 1.5), no Ten Haaf, four paces each way, plain 1,200 floor; `EnergyCalculatorTest` covers the design's table, Tomislav's case (30, 178, 94, sitting, 0.5 kg → 1,740) and the floor
- [x] 1.2 `ActivityLevel` and `GoalPace` values; `EnergyConverters` and `OnboardingSavedState` read 0018's names (Decision 1); `EnergyConvertersTest`; `MigrationTest` and fakes use the new names
- [x] 1.3 `OnboardingViewModel`: own number (toggle, text, validation 1–6,000, floor, reset), saved state, calculator start and save use it; `OnboardingViewModelTest`

## 2. Screens

- [x] 2.1 About you: question and three activity cards; strings en + hr; previews
- [x] 2.2 Your goal: four pace chips with "Per week", meaning lines, floor notice text, Why sheet's pace row and formula text; strings en + hr; previews (each pace, floor)
- [x] 2.3 Your own number in the picked card; calculator row; strings en + hr; previews (own number, below floor, out of range)

## 3. Flows

- [x] 3.1 Update `goal-sample`, `goal-why`, `goal-floor`, `back-keeps-answers`, `calculator-from-goal`, `about-you-empty` and `_peak/about-you-sample.yaml` for the new IDs, texts and numbers, in their own commit saying why; no assertion dropped
- [x] 3.2 New flows `goal-sitting.yaml`, `goal-own-number.yaml`, `goal-own-number-limits.yaml`

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased (Changed), ending with TOM-121
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug` pass (JDK 21); `./gradlew --stop`
- [x] 4.3 Full flow suite on emulator-5554 under the shared lock (`prodRelease`, `APP_ID=dev.coralforge.peak`); report in `.agents/runs/0022-calorie-targets-refine/report.md`

## Workflow follow-up

- Archive before the pull request; the main session merges.

## Notes

- 2026-12-20: Tomislav is 178 cm (the 186 cm in the first draft was the sample person); his case is 1,740 kcal.
- 2026-12-20: Verified on emulator-5554: 9 of 9 changed flows, full suite 70 of 80. The 10 failures all need `launchApp`'s Health Connect grant, which wasn't taking effect on the emulator for a while (main's build failed one of them the same way). All 10 passed on rerun. Report: `.agents/runs/0022-calorie-targets-refine/report.md` (not committed).
