# Tasks: 0059 Progress says when only the period is empty, and remembers it

- [x] 1.1 Tell "none in this period" from "none at all", and keep Progress's period in its saved state; unit tests
- [x] 2.1 The two texts on the cards and Weight history, with test IDs; previews, Croatian
- [x] 3.1 New flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-171
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; Peak really ended with `am kill`; report under `.agents/runs/0059-progress-period-empty/`

## Notes

- 2026-12-26: strings, for Tomislav's review:

  | Key | English | Croatian |
  |---|---|---|
  | `progress_weight_empty_period` | No weigh-ins in this period. | Nema vaganja u ovom razdoblju. |
  | `progress_measurements_empty_period` | No measurements in this period. | Nema mjera u ovom razdoblju. |

- 2026-12-26: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed.
- 2026-12-26: flows on emulator-5558, prodRelease: 93 of 93 passed, folders smoke, shared-ui, progress, progress-photos,
  import-export, language and local-data. 73 passed in a first run that was stopped by accident, the other 20 (and the 2
  new ones again) in a second one, after a rebase on v1.0.1 that changed only the version and the changelog. Not run:
  food, health-details, nutrition, onboarding, profile, regimen. Both new flows fail on the build before this change.
- By hand: `am kill` really ended Peak and Progress came back on its dates. With the time zone moved to the next day, 1M
  ending today ended on the new day, and 1M ending on the 25th stayed. Light, dark, and Croatian also at font size 2.0.
  TalkBack wasn't run. Report: `.agents/runs/0059-progress-period-empty/report.md` (not committed).
