# Tasks: 0056 The day of a new photo

- [x] 1.1 A photo's day in `add`, and drafts: copy, save with their entries, clear; unit tests
- [x] 1.2 The picked day as saved state; the camera and the gallery for New measurement; unit tests
- [x] 1.3 The sheet's photos and saved state, saving and Undo with photos; unit tests
- [x] 2.1 The date in Add photo, the places in New measurement; previews, Croatian
- [x] 2.2 Scrolling a form never closes its sheet (found while verifying, 2026-12-26)
- [x] 3.1 New flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased, ending with TOM-166
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Flows on emulator-5558 and the manual scenarios; report under `.agents/runs/0056-photo-day/`

## Notes

- 2026-12-25: strings, for Tomislav's review:

  | Key | English | Croatian |
  |---|---|---|
  | `photos_date` | Date | Datum |
  | `photos_date_taken` | Day it was taken | Dan snimanja |
  | `photos_added_several` | Photos added | Fotografije dodane |
  | `measurement_photos` | Add photos | Dodaj fotografije |
  | `measurement_photos_day` | Photos get the day picked above, whenever they were taken. | Fotografije dobivaju gore odabrani dan, bez obzira na to kad su snimljene. |
  | `measurement_photo_remove` | Remove | Ukloni |

- The side stands under each place, not over the photo's corner: there "Sprijeda" broke inside the word in a large font.
- Opening a place closes the keyboard. Else it came back after the gallery and covered the photos and the message.
- `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed.
- By hand on emulator-5558 (prodRelease), `am kill` with the camera and with the photo picker open (Peak sent to the
  background with Home first): from Add photo with Side or Back and yesterday picked, the photo was saved there; from
  New measurement on yesterday with 94.6 and a Front photo, the sheet came back with all of it and the new Side photo,
  and Save stored them on yesterday.
- 2026-12-26: found while verifying: a quick swipe down in New measurement with its content at the top closed it, and
  what was typed was gone. Tried with adb swipes: main (a23b03c) does it too, with the keyboard open or not. With the
  fix it stayed open in all 8 tries, slow and quick, at the top and scrolled.
- 2026-12-26: the flows' helpers scroll New measurement to its very end before Save: half behind the keyboard, Maestro's
  tap typed a 3 into Chest. A person can scroll it clear of the keyboard.
- 2026-12-26: `PhotoFilesTest` passed on emulator-5558, with the new test for photos that wait for Save.
- 2026-12-25 and 26: flows on emulator-5558, prodRelease, on part 2's build (change 0057, which contains this one): 174 of
  174 passed, folders smoke, shared-ui, local-data, progress-photos, progress, import-export, profile, regimen, nutrition
  and food. 152 passed in the main run; 21 food flows were rerun because the emulator froze and was rebooted, and 6
  progress flows because their steps changed, with the same app code. Later commits bring in main's new icon and touch
  only docs. Not run: health-details, language, onboarding. Report: `.agents/runs/0056-photo-day/report.md` (not committed).
