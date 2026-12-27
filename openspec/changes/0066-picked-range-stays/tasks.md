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
- [ ] 4.3 Flows on emulator-5558, and the next day by hand; report under `.agents/runs/0066-picked-range-stays/`

## Notes

- 2026-12-27: no new strings.
