# Tasks: 0055 Shared composables

- [x] 1.1 The shared components with previews, the copies replaced
- [x] 1.2 `PeakCard` and `SkeletonBlock` moved, Stats removed
- [x] 2.1 Home's times follow the phone's clock; unit test (own commit)
- [x] 2.2 The opened photo's date and Delete photo wrap (own commit)
- [x] 3.1 The Sleep flows accept both formats and compare the tile with the screen (own commit)
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-167
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 The whole flow suite on emulator-5558, before and after screenshots; report under
      `.agents/runs/0055-shared-composables/`

## Notes

- 2026-12-25: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (646 unit tests).
- 2026-12-25: the whole suite on emulator-5558 (prodRelease, everything without the tag no-health-connect), for this
  change and 0054 together: 200 of 201 passed in one run. `food/barcode-offline-unknown` failed: after the flow's
  airplane mode Peak still said offline. Nothing in this change touches that lookup, and the flow passed when run again
  on the same build. `nutrition/date-past-day` had one scroll step corrected after the run and passed again. JUnit and
  screenshots: `.agents/runs/0055-shared-composables/` (not committed).
- Before and after: 374 screenshots of the same name from the runs of 2026-12-24 and this one were compared by program,
  and the ones that differ most on screens with a merged component were looked at. Compare's content sits 8 dp higher;
  otherwise only the differences listed in `proposal.md`.
- By hand: Home's Sleep tile with the phone on 24 hours ("23:00 – 23:30") and on 12 ("11:00 PM – 11:30 PM"); the opened
  photo in Croatian at font sizes 1.0 and 2.0.
- 2026-12-25: no new texts. `common_delete` and `common_cancel` are the old `daytype_delete_confirm` and
  `daytype_delete_cancel` under a shared name; the unused `stats_*` texts are gone.
