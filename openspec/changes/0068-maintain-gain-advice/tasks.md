# Tasks: 0068 Weekly weight advice for Maintain and Gain

## 1. Data and logic

- [ ] 1.1 `WeightAdvice` and `WeightAdvisor`: the rules for Maintain and Gain, with unit tests for every rule and edge;
      Lose's tests stay as they are

## 2. Screens

- [ ] 2.1 `WeightAdviceBanner`: the new texts, test IDs and previews; strings in `values` and `values-hr`

## 3. Flows

- [ ] 3.1 `push-fixtures.sh`: made-up weigh-ins for the new cases; the seven new `progress/advice-*.yaml` flows
- [ ] 3.2 `advice-other-goal.yaml` says why there is still no banner, in its own commit

## 4. Changelog, checks and verification

- [ ] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-161
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 Flows on emulator-5558, and the banner by hand in dark, large text and Croatian; report under
      `.agents/runs/0068-maintain-gain-advice/`

## Notes
