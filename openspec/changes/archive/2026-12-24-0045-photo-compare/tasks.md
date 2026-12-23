# Tasks: 0045 Compare progress photos

- [x] 1.1 `PhotoComparison` and `PhotoCompareViewModel`, with unit tests
- [x] 2.1 Compare screen and slider, with previews and Croatian strings
- [x] 2.2 Compare first and latest on Photos, and the route
- [x] 3.1 Flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-113
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558, and the manual scenarios; report under `.agents/runs/0045-photo-compare/`

## Notes

- 2026-12-24: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (552 unit
  tests), and `PhotoSliderAccessibilityTest` on the emulator (2 of 2).
- 2026-12-24: Flows on emulator-5558 (prodRelease, 5233451): progress-photos, progress, shared-ui, local-data and
  smoke, 44 of 44 passed. Report: `.agents/runs/0045-photo-compare/report.md` (not committed).
- 2026-12-24: TalkBack itself wasn't tried; turning it on wedged the emulator.

Strings (English, Croatian for review):

| Key | English | Croatian |
|---|---|---|
| `photos_compare` | Compare first and latest | Usporedi prvu i zadnju |
| `compare_title` | Compare | Usporedba |
| `compare_swap` | Swap the photos | Zamijeni fotografije |
| `compare_side_by_side` | Side by side | Usporedno |
| `compare_slider_mode` | Slider | Klizač |
| `compare_slider` | %1$s on the left %2$d%%, %3$s on the rest | %1$s na lijevih %2$d %%, %3$s na ostatku |
| `compare_time` | Time | Vrijeme |
| `compare_choose` | Choose a photo | Odaberi fotografiju |
| `compare_needs_two` | Add two photos from this angle to compare them. | Za usporedbu dodaj dvije fotografije iz ovog kuta. |
| `compare_private` | Photos stay in Peak on this phone, not in your gallery or Google’s backup. | Fotografije ostaju u Peaku na ovom mobitelu, a ne u galeriji ni u Googleovoj sigurnosnoj kopiji. |
| `compare_weeks` | %d week / weeks | %d tjedan / tjedna / tjedana |
