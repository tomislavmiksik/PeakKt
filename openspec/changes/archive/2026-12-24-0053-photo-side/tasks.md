# Tasks: 0053 Pick a progress photo's side

- [x] 1.1 The side of a new photo as saved state for the camera and the gallery, and moving a photo; unit tests
- [x] 2.1 The side in Add photo and in the opened photo, the empty tab's button, scrolling to the photo; previews,
      Croatian
- [x] 3.1 The existing flows go through Add photo for the first photo (own commit)
- [x] 3.2 New flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-170
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558 and the manual scenarios; report under `.agents/runs/0053-photo-side/`

## Notes

- 2026-12-24: strings, for Tomislav's review. New: `photos_angle` "Angle" / "Kut". Removed: `photos_take_first`
  "Take first photo" / "Snimi prvu fotografiju"; the empty tab uses `photos_add` "Add photo" / "Dodaj fotografiju".
- 2026-12-24: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (638 unit tests).
- By hand on emulator-5558 (prodRelease): `am kill` with the camera open (Back picked) and with the photo picker
  open (Side picked; Peak sent to the background with Home first, because Android doesn't end an app that is
  visible behind the picker): both photos were saved under the picked side. With 15 newer photos, an older one
  added or moved scrolls into view. Dark theme, and Croatian at font sizes 1.3 and 2.0.
- Not changed: at font size 2.0 in Croatian the date on the opened photo breaks inside the year, next to
  "Izbriši fotografiju". That row is as it was before this change.
- 2026-12-24: flows on emulator-5558 (prodRelease, a59c56f): 57 of 57, folders progress, progress-photos, shared-ui,
  smoke and local-data. Report: `.agents/runs/0053-photo-side/report.md` (not committed).
