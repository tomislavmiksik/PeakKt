# Tasks: 0034 Weekly weight advice on Progress

## 1. Data and logic

- [x] 1.1 `WeightTrend`: a minimum number of weigh-in days for the weekly average and change, with unit tests
- [x] 1.2 `WeightAdvisor` and `WeightAdvice` with unit tests for every rule, boundary, gap, goal and floor
- [x] 1.3 `ProgressViewModel`: regimen and tracking, the advice for today, with unit tests (failed regimen read is an error)

## 2. Screens

- [x] 2.1 `WeightAdviceBanner` with previews; its place on Progress; test IDs
- [x] 2.2 Strings in `values` and `values-hr`; table under Notes

## 3. Flows

- [x] 3.1 `push-fixtures.sh`: made-up weigh-ins for the advice; helpers for the goal and the import
- [x] 3.2 The nine `progress/advice-*.yaml` flows

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-102
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; report under `.agents/runs/0034-weekly-weight-advice/`

## Notes

- 2026-12-23: Spec written by the TOM-102 lane; decisions taken under Tomislav's standing
  instruction (see proposal.md).
- 2026-12-23: Verification on emulator-5558 (prodRelease): `./gradlew testDevDebugUnitTest detekt
  lintDevDebug assembleProdRelease` passed. `progress/` (with the nine new flows), `import-export/` and
  `profile/`: 48 of 48 passed. Then only the On track banner's tint changed (`positiveSoft`), and
  the nine advice flows passed again on that build. Report:
  `.agents/runs/0034-weekly-weight-advice/report.md` (not committed).
- 2026-12-23: Seen on the way: the weight card's Per week tile spreads the change over the chosen
  range, so it can read −0.3 kg while the banner says 0.5–1% a week from the last two weeks. Not
  changed here.
- 2026-12-23: New strings for Tomislav's review (English and Croatian; the titles are bold):

| Key | English | Croatian |
|---|---|---|
| `progress_advice_on_track_title` | On track: | Na dobrom putu: |
| `progress_advice_on_track` | losing 0.5–1% a week. Keep your blocks as they are. | gubiš 0,5–1 % tjedno. Zadrži blokove kakvi jesu. |
| `progress_advice_on_track_macros` | losing 0.5–1% a week. Keep your targets as they are. | gubiš 0,5–1 % tjedno. Zadrži ciljeve kakvi jesu. |
| `progress_advice_fast_title` | Losing fast: | Brzo mršaviš: |
| `progress_advice_fast` | more than 1% a week. Consider adding one carb block on training days. | više od 1 % tjedno. Razmisli o jednom bloku ugljikohidrata više na dane treninga. |
| `progress_advice_fast_macros` | more than 1% a week. Consider adding %1$d g of carbs (about %2$d kcal) on training days. | više od 1 % tjedno. Razmisli o %1$d g ugljikohidrata više (oko %2$d kcal) na dane treninga. |
| `progress_advice_stalled_title` | Little or no weight loss for 2 weeks. | Već 2 tjedna težina pada malo ili nimalo. |
| `progress_advice_stalled` | Check your weigh-ins and steps first, then consider removing one carb block on rest days. | Prvo provjeri vaganja i korake, a zatim razmisli o jednom bloku ugljikohidrata manje na dane odmora. |
| `progress_advice_stalled_macros` | Check your weigh-ins and steps first, then consider removing %1$d g of carbs (about %2$d kcal) on rest days. | Prvo provjeri vaganja i korake, a zatim razmisli o %1$d g ugljikohidrata manje (oko %2$d kcal) na dane odmora. |
| `progress_advice_rest_low` | Check your weigh-ins and steps. Your rest days are already low, so keep your blocks as they are. | Provjeri vaganja i korake. Dani odmora već su ti niski, pa zadrži blokove kakvi jesu. |
| `progress_advice_rest_low_macros` | Check your weigh-ins and steps. Your rest days are already low, so keep your targets as they are. | Provjeri vaganja i korake. Dani odmora već su ti niski, pa zadrži ciljeve kakvi jesu. |
