# Tasks: 0063 Swipe between months in the calendar

- [x] 1.1 Months as pages, six weeks each; unit tests
- [x] 2.1 The month in a pager, the arrows on its state; previews, one mid-swipe
- [x] 3.1 Flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-175
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558; light, dark, large font and quick arrow taps by hand; report under
  `.agents/runs/0063-calendar-swipe/`

## Notes

- 2026-12-27: no new strings.
- 2026-12-27: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed.
- 2026-12-27: flows on emulator-5558, prodRelease: 169 of 169 passed at the first run: progress 49, nutrition 30, food 22,
  progress-photos 20, health-details 13, shared-ui 15, import-export 15, language 4, smoke 1. Not run: home, local-data,
  onboarding, profile, regimen (no calendar there).
- By hand: light, dark, mid-swipe, font size 2.0, landscape with scrolling from the month, and quick arrow taps (four
  taps, four months). Not tried: TalkBack, and right-to-left, which Peak's two languages don't use.
- Report: `.agents/runs/0063-calendar-swipe/report.md` (not committed).
