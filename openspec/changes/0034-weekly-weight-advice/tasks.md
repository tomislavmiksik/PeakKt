# Tasks: 0034 Weekly weight advice on Progress

## 1. Data and logic

- [ ] 1.1 `WeightTrend`: a minimum number of weigh-in days for the weekly average and change, with unit tests
- [ ] 1.2 `WeightAdvisor` and `WeightAdvice` with unit tests for every rule, boundary, gap, goal and floor
- [ ] 1.3 `ProgressViewModel`: regimen and tracking, the advice for today, with unit tests (failed regimen read is an error)

## 2. Screens

- [ ] 2.1 `WeightAdviceBanner` with previews; its place on Progress; test IDs
- [ ] 2.2 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [ ] 3.1 `push-fixtures.sh`: made-up weigh-ins for the advice; helpers for the goal and the import
- [ ] 3.2 The nine `progress/advice-*.yaml` flows

## 4. Changelog, checks and verification

- [ ] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-102
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 Flows on emulator-5558; report under `.agents/runs/0034-weekly-weight-advice/`

## Notes

- 2026-12-23: Spec written by the TOM-102 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
