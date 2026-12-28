# Tasks: 0068 Weekly weight advice for Maintain and Gain

## 1. Data and logic

- [x] 1.1 `WeightAdvice` and `WeightAdvisor`: the rules for Maintain and Gain, with unit tests for every rule and edge;
      Lose's tests stay as they are

## 2. Screens

- [x] 2.1 `WeightAdviceBanner`: the new texts, test IDs and previews; strings in `values` and `values-hr`

## 3. Flows

- [x] 3.1 `push-fixtures.sh`: made-up weigh-ins for the new cases; the seven new `progress/advice-*.yaml` flows
- [x] 3.2 `advice-other-goal.yaml` says why there is still no banner, in its own commit

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-161
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558, and the banner by hand in dark, large text and Croatian; report under
      `.agents/runs/0068-maintain-gain-advice/`

## Notes

- 2026-12-28: New strings for Tomislav's review (English and Croatian; the titles are bold):

| Key | English | Croatian |
|---|---|---|
| `progress_advice_steady` | your weight is steady. Keep your blocks as they are. | težina ti je stabilna. Zadrži blokove kakvi jesu. |
| `progress_advice_steady_macros` | your weight is steady. Keep your targets as they are. | težina ti je stabilna. Zadrži ciljeve kakvi jesu. |
| `progress_advice_on_pace` | gaining at about your pace. Keep your blocks as they are. | dobivaš na težini otprilike svojim tempom. Zadrži blokove kakvi jesu. |
| `progress_advice_on_pace_macros` | gaining at about your pace. Keep your targets as they are. | dobivaš na težini otprilike svojim tempom. Zadrži ciljeve kakvi jesu. |
| `progress_advice_losing_title` | Losing weight for 2 weeks. | Već 2 tjedna gubiš na težini. |
| `progress_advice_gaining_title` | Gaining weight for 2 weeks. | Već 2 tjedna dobivaš na težini. |
| `progress_advice_gaining_slowly_title` | Gaining less than planned for 2 weeks. | Već 2 tjedna dobivaš na težini manje od planiranog. |
| `progress_advice_gaining_fast_title` | Gaining faster than planned for 2 weeks. | Već 2 tjedna dobivaš na težini brže od planiranog. |
| `progress_advice_add` | Consider adding one carb block on training days. | Razmisli o jednom bloku ugljikohidrata više na dane treninga. |
| `progress_advice_add_macros` | Consider adding %1$d g of carbs (about %2$d kcal) on training days. | Razmisli o %1$d g ugljikohidrata više (oko %2$d kcal) na dane treninga. |
| `progress_advice_remove` | Consider removing one carb block on rest days. | Razmisli o jednom bloku ugljikohidrata manje na dane odmora. |
| `progress_advice_remove_macros` | Consider removing %1$d g of carbs (about %2$d kcal) on rest days. | Razmisli o %1$d g ugljikohidrata manje (oko %2$d kcal) na dane odmora. |

- 2026-12-28: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed, 714 unit tests. Lose's tests are
  unchanged; "other goals, and no goal, get no advice" is now about no goal only.
- 2026-12-28: flows on emulator-5558, prodRelease at bda5477: 152 of 152 passed in one run without the Mac asleep: progress 59,
  nutrition 30, shared-ui 15, language 4, smoke 1, import-export 15, profile 28 (the last two because the fixture script
  changed). Not run: food, health-details, local-data, onboarding, progress-photos, regimen.
- Earlier runs that don't count: the emulator froze during the first one, and the Mac slept during the first run of
  `progress`, where `tabs-swipe`, `history-photos-then-measurements` and `advice-adjust-macros` failed. All three passed in the
  full run with the Mac awake.
- By hand: every new banner in light, dark, Croatian and at font size 2.0 (English and Croatian); nothing cut off.
- Report: `.agents/runs/0068-maintain-gain-advice/report.md` (not committed).
