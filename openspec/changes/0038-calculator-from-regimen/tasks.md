# Tasks: 0038 Block calculator from My regimen and the weight advice

## 1. Data and logic

- [x] 1.1 `regimen.targetsChangedOn` (Room 11), written with the targets; `MigrationTest` 10 → 11
- [x] 1.2 `RegimenRepository.saveTargets` and `undoTargets`, with unit tests (past days kept, the date, Undo)
- [x] 1.3 `WeightAdvisor` holds its advice for 14 days, with unit tests
- [x] 1.4 The calculator's changes to its inputs as shared functions; onboarding's tests pass unchanged
- [x] 1.5 `CalculatorViewModel` and `CalculatorNotices`, with unit tests

## 2. Screens

- [x] 2.1 `CalculatorStep` opened again: header, trend row, titles, grams, note and Save, with previews
- [x] 2.2 `CalculatorScreen` with loading and error; `CalculatorRoute` without the bottom bar
- [x] 2.3 My regimen's button and the saved snackbar
- [x] 2.4 Adjust on the weight advice
- [x] 2.5 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [x] 3.1 The four `regimen/calculator-*.yaml` flows
- [x] 3.2 `progress/advice-adjust.yaml` and `progress/advice-adjust-macros.yaml`

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md lines under Unreleased, ending with TOM-125
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; report under `.agents/runs/0038-calculator-from-regimen/`

## Notes

- 2026-12-23: Spec written by the TOM-125 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
- 2026-12-23: Verification on emulator-5558 (prodRelease): `./gradlew testDevDebugUnitTest detekt
  lintDevDebug assembleProdRelease` passed, and `MigrationTest` and `NutritionDaoTest` on the device.
  `onboarding/`, `progress/`, `nutrition/` and `regimen/`: 81 of 81 flows passed, two of them
  (`health-connect-sync`, `progress/first-day`) in a rerun, because the emulator's keyboard hadn't
  opened. Report: `.agents/runs/0038-calculator-from-regimen/report.md` (not committed).
- 2026-12-23: Seen on the way: at font size 1.5 in Croatian, "ugljikohidrata" breaks in the middle on
  the calculator's carbs tile, in onboarding too. Not changed here.
- 2026-12-23: New strings for Tomislav's review:

| Key | English | Croatian |
|---|---|---|
| `regimen_calculate` | Calculate blocks from calories | Izračunaj blokove iz kalorija |
| `regimen_calculate_macros` | Calculate targets from calories | Izračunaj ciljeve iz kalorija |
| `calculator_title_macros` | What are your daily targets? | Koji su tvoji dnevni ciljevi? |
| `calculator_body` | Change the calories and Peak suggests new blocks, or change any block with − and +. Nothing changes until you save. | Promijeni kalorije i Peak će predložiti nove blokove, ili promijeni bilo koji blok s − i +. Ništa se ne mijenja dok ne spremiš. |
| `calculator_body_macros` | Change the calories and Peak suggests new grams, or change any of them with − and +. Nothing changes until you save. | Promijeni kalorije i Peak će predložiti nove grame, ili ih promijeni s − i +. Ništa se ne mijenja dok ne spremiš. |
| `calculator_training_now` | Your training day now | Tvoj dan treninga sada |
| `calculator_rest_now` | Your rest day now | Tvoj dan odmora sada |
| `calculator_applies_note` | Applies from today to Training and Rest. Past days keep their goal. | Vrijedi od danas za Trening i Odmor. Prošli dani zadržavaju svoj cilj. |
| `calculator_save` | Save | Spremi |
| `calculator_saved` | New blocks apply from today | Novi blokovi vrijede od danas |
| `calculator_saved_macros` | New targets apply from today | Novi ciljevi vrijede od danas |
| `calculator_undo` | Undo | Poništi |
| `calculator_save_failed_macros` | Couldn’t save your targets. Try again. | Spremanje ciljeva nije uspjelo. Pokušaj ponovno. |
| `calculator_error_body` | Peak couldn’t read your saved targets. Try again. | Peak ne može pročitati tvoje spremljene ciljeve. Pokušaj ponovno. |
| `calculator_hidden_macros_macros` | Calories include ~%1$d%% hidden macros (fat in meat, protein in grains). Grams change in steps of your block sizes, so they can land a little off what you typed. | Kalorije uključuju ~%1$d%% skrivenih makronutrijenata (mast u mesu, proteini u žitaricama). Grami se mijenjaju u koracima veličine tvojih blokova pa mogu malo odstupati od upisanog. |
| `calculator_less_protein` | Less protein | Manje proteina |
| `calculator_more_protein` | More protein | Više proteina |
| `calculator_less_carbs` | Less carbs | Manje ugljikohidrata |
| `calculator_more_carbs` | More carbs | Više ugljikohidrata |
| `calculator_less_fat` | Less fat | Manje masti |
| `calculator_more_fat` | More fat | Više masti |
| `calculator_from_trend` | From your weight trend | Iz trenda tvoje težine |
| `calculator_trend_rest_less` | One carb block less on rest days | Jedan blok ugljikohidrata manje na dane odmora |
| `calculator_trend_training_more` | One carb block more on training days | Jedan blok ugljikohidrata više na dane treninga |
| `calculator_trend_rest_less_macros` | %1$d g of carbs less on rest days | %1$d g ugljikohidrata manje na dane odmora |
| `calculator_trend_training_more_macros` | %1$d g of carbs more on training days | %1$d g ugljikohidrata više na dane treninga |
| `progress_advice_adjust` | Adjust | Prilagodi |
