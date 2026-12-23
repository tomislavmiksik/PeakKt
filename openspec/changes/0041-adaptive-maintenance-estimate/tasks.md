# Tasks: 0041 Maintenance measured from your food log and weigh-ins

## 1. Data and logic

- [x] 1.1 Logged kcal per day from the food log (DAO query and `NutritionRepository`), with a unit test
- [x] 1.2 `MaintenanceMeter`, with unit tests: stable weight, losing, gaps, half-logged days, a new target, limits
- [x] 1.3 `EnergyCalculator` takes the measured maintenance, with its step for "Why this number?"
- [x] 1.4 `CalculatorViewModel` reads the history for Goal and Recalculate, with unit tests

## 2. Screens

- [ ] 2.1 The line and the row in "Why this number?", with previews
- [ ] 2.2 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [ ] 3.1 Fixtures: food logs and weigh-ins of up to five weeks in `push-fixtures.sh`; helper `_peak/import-food-log.yaml`
- [ ] 3.2 `profile/measured-four-weeks.yaml`, `measured-two-weeks.yaml`, `measured-gaps.yaml`, `measured-own-number.yaml`
- [ ] 3.3 `onboarding/goal-why.yaml` checks that onboarding has no such line

## 4. Changelog, checks and verification

- [ ] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-157
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 Flows on emulator-5558; report under `.agents/runs/0041-adaptive-maintenance-estimate/`

## Notes

- 2026-12-23: Spec written by the TOM-157 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
