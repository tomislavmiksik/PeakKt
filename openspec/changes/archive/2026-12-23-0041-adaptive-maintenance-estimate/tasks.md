# Tasks: 0041 Maintenance measured from your food log and weigh-ins

## 1. Data and logic

- [x] 1.1 Logged kcal per day from the food log (DAO query and `NutritionRepository`), with a unit test
- [x] 1.2 `MaintenanceMeter`, with unit tests: stable weight, losing, gaps, half-logged days, a new target, limits
- [x] 1.3 `EnergyCalculator` takes the measured maintenance, with its step for "Why this number?"
- [x] 1.4 `CalculatorViewModel` reads the history for Goal and Recalculate, with unit tests

## 2. Screens

- [x] 2.1 The line and the row in "Why this number?", with previews
- [x] 2.2 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [x] 3.1 Fixtures: food logs and weigh-ins of up to five weeks in `push-fixtures.sh`; helper `_peak/import-food-log.yaml`
- [x] 3.2 `profile/measured-four-weeks.yaml`, `measured-two-weeks.yaml`, `measured-gaps.yaml`, `measured-own-number.yaml`
- [x] 3.3 `onboarding/goal-why.yaml` checks that onboarding has no such line

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-157
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; report under `.agents/runs/0041-adaptive-maintenance-estimate/`

## Notes

- 2026-12-23: Spec written by the TOM-157 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
- 2026-12-23: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (504 unit tests).
- 2026-12-23: The whole suite on emulator-5558 (prodRelease, 920e120): the latest result of all 151 flows is
  a pass. `food/search-offline` failed once while the Mac was going in and out of sleep and passed when
  rerun. The two `no-health-connect` flows need the Android 13 emulator and didn't run. Report:
  `.agents/runs/0041-adaptive-maintenance-estimate/report.md` (not committed).
- 2026-12-23: By hand: the sheet in dark theme, and in Croatian at font size 1.3.
- 2026-12-23: New strings for Tomislav's review:

| Key | English | Croatian |
|---|---|---|
| `onboarding_why_source_formula` | This number comes from the formula. Log food and weigh-ins for a few weeks and Peak measures it instead. | Ovaj broj dolazi iz formule. Bilježi hranu i vaganja nekoliko tjedana pa će ga Peak izmjeriti. |
| `onboarding_why_source_partly` | Mostly from the formula, partly measured from %1$d days of your food log and weigh-ins. | Uglavnom iz formule, djelomično izmjereno iz %1$d dana tvojeg dnevnika hrane i vaganja. |
| `onboarding_why_source_measured` | Mostly measured from %1$d days of your food log and weigh-ins, partly from the formula. | Uglavnom izmjereno iz %1$d dana tvojeg dnevnika hrane i vaganja, djelomično iz formule. |
| `onboarding_why_row_measured` | With your food log and weigh-ins | Uz dnevnik hrane i vaganja |
