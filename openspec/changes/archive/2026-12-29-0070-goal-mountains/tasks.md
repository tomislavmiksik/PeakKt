# Tasks: 0070 Mountains on the goal cards

## 1. Screens

- [x] 1.1 Move the drawing of Home's mountain to `ui/base/components/Mountain.kt`; Home looks as before
- [x] 1.2 Your goal's cards draw their three mountains with it, with previews

## 2. Flows

- [x] 2.1 The flow the VERIFY line names

## 3. Changelog, checks and verification

- [x] 3.1 CHANGELOG.md line under Unreleased, ending with TOM-126
- [x] 3.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 3.3 Flows on emulator-5558, and the cards and Home by eye in light and dark; report under
      `.agents/runs/0070-goal-mountains/`

## Notes

- 2026-12-29: no new strings.
- 2026-12-29: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed, 716 unit tests.
- 2026-12-29: flows on emulator-5558, prodRelease: 87 flows, all passed at the first run: onboarding 26, profile 28,
  shared-ui 15, smoke 1, language 4, health-details 13. Not run: food, import-export, local-data, nutrition, progress,
  progress-photos, regimen.
- By eye: the three cards in light and dark. Home before and after: the mountain differs only in edge pixels, by at most
  11 of 255 in light and 13 in dark.
- Report: `.agents/runs/0070-goal-mountains/report.md` (not committed).
