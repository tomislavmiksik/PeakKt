# Tasks: 0038 Block calculator from My regimen and the weight advice

## 1. Data and logic

- [ ] 1.1 `regimen.targetsChangedOn` (Room 11), written with the targets; `MigrationTest` 10 → 11
- [ ] 1.2 `RegimenRepository.saveTargets` and `undoTargets`, with unit tests (past days kept, the date, Undo)
- [ ] 1.3 `WeightAdvisor` holds its advice for 14 days, with unit tests
- [ ] 1.4 The calculator's changes to its inputs as shared functions; onboarding's tests pass unchanged
- [ ] 1.5 `CalculatorViewModel` and `CalculatorNotices`, with unit tests

## 2. Screens

- [ ] 2.1 `CalculatorStep` opened again: header, trend row, titles, grams, note and Save, with previews
- [ ] 2.2 `CalculatorScreen` with loading and error; `CalculatorRoute` without the bottom bar
- [ ] 2.3 My regimen's button and the saved snackbar
- [ ] 2.4 Adjust on the weight advice
- [ ] 2.5 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [ ] 3.1 The four `regimen/calculator-*.yaml` flows
- [ ] 3.2 `progress/advice-adjust.yaml` and `progress/advice-adjust-macros.yaml`

## 4. Changelog, checks and verification

- [ ] 4.1 CHANGELOG.md lines under Unreleased, ending with TOM-125
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 Flows on emulator-5558; report under `.agents/runs/0038-calculator-from-regimen/`

## Notes

- 2026-12-23: Spec written by the TOM-125 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
