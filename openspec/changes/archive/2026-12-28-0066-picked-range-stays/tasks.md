# Tasks: 0066 A picked date range stays on its dates

## 1. Data and logic

- [x] 1.1 A picked range stays in `PeriodSelection` and in the saved period; unit tests over midnight and after a restart
- [x] 1.2 Progress takes the new day when it is back in view, and Log weight leaves a picked range; unit tests

## 2. Screens

- [x] 2.1 A preset after a picked range ends today in `CalendarDialog`; its previews are unchanged

## 3. Flows

- [x] 3.1 The two flows the VERIFY lines name

## 4. Changelog, checks and verification

- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-177
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558, and the next day by hand; report under `.agents/runs/0066-picked-range-stays/`

## Notes

- 2026-12-27: no new strings.
- 2026-12-27: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed, 697 unit tests.
- 2026-12-28: flows on emulator-5558, prodRelease: 171 of 171 passed at the first run: progress 51, nutrition 30, food 22,
  progress-photos 20, shared-ui 15, import-export 15, health-details 13, language 4, smoke 1. Not run: local-data,
  onboarding, profile, regimen. `picked-range-to-preset` fails on the build before this change; `picked-range-remembered`
  can't, because within one day both builds do the same.
- By hand, with the time zone moved to the next day and put back: Dec 26 to 27 stayed after `am kill`, forward made it Dec
  27 to 28, and 1M moved from Dec 27 to Dec 28. Not by hand: Peak still open over midnight, and a range saved by an older
  version (both in `ProgressViewModelTest`).
- Not changed: the histories take the new day only when their data loads again, so left open over midnight they can show
  the day before until then.
- Report: `.agents/runs/0066-picked-range-stays/report.md` (not committed).
