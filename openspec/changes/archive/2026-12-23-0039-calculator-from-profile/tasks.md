# Tasks: 0039 Recalculate from Profile, and new blocks after a new goal

## 1. Data and logic

- [x] 1.1 `user.goalKcalIsOwn` (Room 12) and `UserRepository.saveGoal`, with unit tests; `MigrationTest` 11 → 12
- [x] 1.2 About you's and Your goal's changes, their saves and the prefill as shared code; onboarding's tests pass unchanged
- [x] 1.3 `CalculatorViewModel`: the Recalculate and Goal modes, with unit tests
- [x] 1.4 `BlockOfferViewModel`, and Undo of the profile, with unit tests

## 2. Screens

- [x] 2.1 About you and Your goal opened again, with previews
- [x] 2.2 Profile's two rows
- [x] 2.3 The offer sheet, with previews
- [x] 2.4 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [x] 3.1 `profile/recalculate.yaml` and `profile/recalculate-back.yaml`
- [x] 3.2 `profile/goal-offer-update.yaml`, `goal-offer-keep.yaml` and `goal-offer-macros.yaml`

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-125
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 The whole flow suite on emulator-5558; report under `.agents/runs/0039-calculator-from-profile/`

## Notes

- 2026-12-23: Spec written by the TOM-125 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
- 2026-12-23: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (481 unit
  tests), and `MigrationTest` on emulator-5558. The five new flows passed on the emulator.
- 2026-12-23: The whole suite on emulator-5558 (prodRelease): 147 of 147 flows passed, run in parts on
  the same build, because the emulator crashed twice (09:26 and 10:03) and the flows without a result
  ran after each restart. The two `no-health-connect` flows need the Android 13 emulator and didn't
  run. Report: `.agents/runs/0039-calculator-from-profile/report.md` (not committed).
- 2026-12-23: By hand: 92 kg typed in About you is still there after Android stops the app; the offer
  sheet in dark theme, in Croatian and at font size 1.3.
- 2026-12-23: New strings for Tomislav's review:

| Key | English | Croatian |
|---|---|---|
| `profile_goal_pace` | Goal and pace | Cilj i tempo |
| `profile_goal_pace_sub` | %1$s · %2$s | %1$s · %2$s |
| `profile_goal_pace_own` | %1$s · Your own number | %1$s · tvoj broj |
| `profile_goal_pace_kcal` | %1$s kcal | %1$s kcal |
| `profile_recalculate` | Recalculate from my goal | Ponovno izračunaj iz mog cilja |
| `profile_recalculate_sub` | new blocks from your weight, goal and pace | novi blokovi iz tvoje težine, cilja i tempa |
| `profile_recalculate_sub_macros` | new targets from your weight, goal and pace | novi ciljevi iz tvoje težine, cilja i tempa |
| `calculator_goal_save_failed` | Couldn’t save your goal. Try again. | Spremanje cilja nije uspjelo. Pokušaj ponovno. |
| `offer_title` | Update your blocks? | Ažurirati blokove? |
| `offer_title_macros` | Update your targets? | Ažurirati ciljeve? |
| `offer_body` | Your goal is now %1$s kcal a day. These blocks fit it. | Tvoj cilj je sada %1$s kcal dnevno. Ovi blokovi mu odgovaraju. |
| `offer_body_macros` | Your goal is now %1$s kcal a day. These targets fit it. | Tvoj cilj je sada %1$s kcal dnevno. Ovi dnevni ciljevi mu odgovaraju. |
| `offer_now` | Now | Sada |
| `offer_suggested` | Suggested | Prijedlog |
| `offer_update` | Update blocks | Ažuriraj blokove |
| `offer_update_macros` | Update targets | Ažuriraj ciljeve |
| `offer_keep` | Keep current blocks | Zadrži trenutne blokove |
| `offer_keep_macros` | Keep current targets | Zadrži trenutne ciljeve |
