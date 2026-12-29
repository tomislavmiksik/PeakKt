# Tasks: 0069 Measurement history's dates with photo days

## 1. Data and logic

- [x] 1.1 `MeasurementHistoryState` gives the first day it can list, and `rows` uses it; unit tests for only photos, an
      older and a newer photo, a body part without entries, and neither

## 2. Screens

- [x] 2.1 `PeriodPicker` and `CalendarDialog` take where All starts, by default the first day with an entry; Measurement
      history passes its first listed day. Preview with only photos

## 3. Flows

- [x] 3.1 The flows the VERIFY lines name

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-179
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558, and the screen by hand in dark, large text and Croatian; report under
      `.agents/runs/0069-photo-days-date-bar/`

## Notes

- 2026-12-28: no new strings.
- 2026-12-28: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed, 716 unit tests.
- 2026-12-28: `history-photos-dates` and `history-only-photos` failed at the date bar on the build without this change.
- 2026-12-29: flows on emulator-5558, prodRelease at d2098e0: 143 flows, 141 passed at the first run and 2 on one rerun:
  progress 60, progress-photos 20, shared-ui 15, language 4, smoke 1, nutrition 30, health-details 13. Not run: food,
  import-export, local-data, onboarding, profile, regimen.
- The two that failed at first: `history-photos-no-measurements` in onboarding (the height typed as "11886"), and `tabs-swipe`
  (one swipe didn't turn the page). Neither step is touched by this change.
- By hand, with only photos: light, dark, Croatian, font size 2.0, and the calendar; nothing cut off in the date bar.
- Report: `.agents/runs/0069-photo-days-date-bar/report.md` (not committed).
