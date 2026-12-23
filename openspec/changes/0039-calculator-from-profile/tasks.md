# Tasks: 0039 Recalculate from Profile, and new blocks after a new goal

## 1. Data and logic

- [ ] 1.1 `user.goalKcalIsOwn` (Room 12) and `UserRepository.saveGoal`, with unit tests; `MigrationTest` 11 → 12
- [ ] 1.2 About you's and Your goal's changes, their saves and the prefill as shared code; onboarding's tests pass unchanged
- [ ] 1.3 `CalculatorViewModel`: the Recalculate and Goal modes, with unit tests
- [ ] 1.4 `BlockOfferViewModel`, and Undo of the profile, with unit tests

## 2. Screens

- [ ] 2.1 About you and Your goal opened again, with previews
- [ ] 2.2 Profile's two rows
- [ ] 2.3 The offer sheet, with previews
- [ ] 2.4 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [ ] 3.1 `profile/recalculate.yaml` and `profile/recalculate-back.yaml`
- [ ] 3.2 `profile/goal-offer-update.yaml`, `goal-offer-keep.yaml` and `goal-offer-macros.yaml`

## 4. Changelog, checks and verification

- [ ] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-125
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 The whole flow suite on emulator-5558; report under `.agents/runs/0039-calculator-from-profile/`

## Notes

- 2026-12-23: Spec written by the TOM-125 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
