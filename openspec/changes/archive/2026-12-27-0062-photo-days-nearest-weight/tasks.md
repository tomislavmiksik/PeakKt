# Tasks: 0062 Photo days in Measurement history, and the nearest weight

- [x] 1.1 `WeightTrend.nearest`, `PhotoChange`, the open photo's nearest weight, the history's rows; unit tests
- [x] 2.1 The row without a value, the nearest weight's tile, the lines under Compare; strings with Croatian, previews
- [x] 3.1 `compare-side-by-side` checks the lines that explain its "–", in its own commit
- [x] 3.2 New flows the VERIFY lines name; the health seeder writes a weight
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-174
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; light, dark and Croatian at font size 2.0 by hand; report under
  `.agents/runs/0062-photo-days-nearest-weight/`

## Notes

- 2026-12-26: strings, for Tomislav's review:

  | Key | English | Croatian |
  |---|---|---|
  | `photos_approximate` | ≈ %1$s | ≈ %1$s |
  | `photos_day_nearest` | Approximate, from %1$s | Približno, od %1$s |
  | `compare_weight_approximate` | The weight change is approximate. | Promjena težine je približna. |
  | `compare_weight_nearest` | For %1$s it uses the weigh-in from %2$s. | Za %1$s uzeto je vaganje od %2$s. |
  | `compare_weight_missing` | No weigh-in within 7 days of %1$s. | Nema vaganja unutar 7 dana od %1$s. |
  | `compare_waist_missing` | No waist measurement within 14 days of %1$s. | Nema mjerenja struka unutar 14 dana od %1$s. |
  | `compare_weight_same` | The same weigh-in counts for both photos. | Za obje fotografije vrijedi isto vaganje. |
  | `compare_waist_same` | The same waist measurement counts for both photos. | Za obje fotografije vrijedi isto mjerenje struka. |
  | `compare_days_neither` | %1$s or %2$s | %1$s ni %2$s |

- `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed.
- 2026-12-27: flows on emulator-5558, prodRelease: 116 of 116 passed on their latest run: progress 47/47, smoke 1/1, progress-photos 20/20, health-details 13/13, language 4/4, local-data 1/1, import-export 15/15, shared-ui 15/15. Not run:
  food, nutrition, onboarding, profile, regimen (not touched). Two needed a rerun: `advice-few-weigh-ins` ran at
  midnight with CSV files dated the day before, and `photo-day-weight` found another weigh-in that an earlier flow had
  left in Health Connect that day; the flow now writes the day's latest one. The emulator froze once and was rebooted.
- By hand: light, dark, Croatian at font size 2.0. TalkBack itself wasn't run.
- Weights older than 30 days: without Health Connect's past data permission Peak doesn't get them. On the emulator, a
  weight another app wrote 55 days ago was missing without it and there with it. Peak already declares and asks for that
  permission; the older weights come with the first sync after it is allowed. Typed and imported weigh-ins aren't affected.
- Report: `.agents/runs/0062-photo-days-nearest-weight/report.md` (not committed).
