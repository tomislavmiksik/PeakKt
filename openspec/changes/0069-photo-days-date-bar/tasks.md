# Tasks: 0069 Measurement history's dates with photo days

## 1. Data and logic

- [ ] 1.1 `MeasurementHistoryState` gives the first day it can list, and `rows` uses it; unit tests for only photos, an
      older and a newer photo, a body part without entries, and neither

## 2. Screens

- [ ] 2.1 `PeriodPicker` and `CalendarDialog` take where All starts, by default the first day with an entry; Measurement
      history passes its first listed day. Preview with only photos

## 3. Flows

- [ ] 3.1 The flows the VERIFY lines name

## 4. Changelog, checks and verification

- [ ] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-179
- [ ] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [ ] 4.3 Flows on emulator-5558, and the screen by hand in dark, large text and Croatian; report under
      `.agents/runs/0069-photo-days-date-bar/`

## Notes

- 2026-12-28: no new strings.
