# Tasks: 0052 Sleep tile says Yesterday

- [x] 1.1 The day of Home's sleep reaches the tile; unit test for today, yesterday and after midnight
- [x] 2.1 "Yesterday" on the tile, large text; previews
- [x] 3.1 Flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-169
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; report under `.agents/runs/0052-sleep-tile-yesterday/`

## Notes

- 2026-12-24: no new strings; the tile uses `common_yesterday` ("Yesterday", "Jučer").
- 2026-12-24: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (633 unit tests).
- 2026-12-24: flows on emulator-5558 (prodRelease, 583da5e): 27 of 27, folders health-details, shared-ui, smoke,
  local-data and language, and nutrition's two home-card flows. Report:
  `.agents/runs/0052-sleep-tile-yesterday/report.md` (not committed).
- By hand: Croatian at font sizes 1.3 and 2.0, dark theme. "Yesterday" is inside the tile's one TalkBack element;
  TalkBack itself wasn't run.
- `HealthSnapshot` is a Room table, so the sleep's day is an ignored property: no new column, no migration.
