# Tasks: 0044 Progress photos

- [x] 1.1 `PhotoFiles` and `ProgressPhotoRepository`, backup rules, with unit and instrumented tests
- [x] 1.2 `ProgressPhotosViewModel` with unit tests
- [x] 2.1 Photos tab, add and photo sheets, with previews and Croatian strings
- [x] 2.2 Tabs on Progress
- [x] 3.1 `push-photos.sh` and the flows the VERIFY lines name
- [x] 4.1 CHANGELOG.md line under Unreleased (Added), ending with TOM-113
- [x] 4.2 `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` on JDK 21
- [x] 4.3 Merged manifest before and after
- [x] 4.4 Flows on emulator-5558, and the manual scenarios; report under `.agents/runs/0044-progress-photos/`

## Notes

- 2026-12-23: `./gradlew testDevDebugUnitTest detekt lintDevDebug assembleProdRelease` passed (542 unit
  tests), and `PhotoFilesTest` on the emulator (3 of 3).
- 2026-12-23: Flows on emulator-5558 (prodRelease, f73ca95): progress-photos, import-export, progress,
  shared-ui, local-data and smoke, 53 of 55. `progress/log-measurements` and `progress/measurement-chart`
  passed on one rerun: Maestro's `hideKeyboard` had gone Back out of the sheet. Report:
  `.agents/runs/0044-progress-photos/report.md` (not committed).
- 2026-12-23: Android's photo picker hands PNGs over without their camera data, so the day falls back to the
  one the picker gives.
- 2026-12-23: Merged manifest before and after: the same, except for a comment.
- For Tomislav: `READ_MEDIA_IMAGES` and `READ_MEDIA_VISUAL_USER_SELECTED` in the manifest are used by nothing.
  Google Play asks apps that declare the first to justify it. Removing them is left to him.
- For Tomislav: Profile's coming-soon row "Back up to Google Drive" says "meals, measurements and photos",
  which no longer matches the decision above.

Strings (English, Croatian for review):

| Key | English | Croatian |
|---|---|---|
| `photos_tab` | Photos | Fotografije |
| `photos_empty_title` | Progress photos | Fotografije napretka |
| `photos_empty_body` | Same angle, same light, every 2 weeks. Photos stay in Peak on this phone, not in your gallery or Google’s backup. | Isti kut, isto svjetlo, svaka 2 tjedna. Fotografije ostaju u Peaku na ovom mobitelu, a ne u galeriji ni u Googleovoj sigurnosnoj kopiji. |
| `photos_take_first` | Take first photo | Snimi prvu fotografiju |
| `photos_choose` | Choose from gallery | Odaberi iz galerije |
| `photos_add` | Add photo | Dodaj fotografiju |
| `photos_take` | Take photo | Snimi fotografiju |
| `photos_front` | Front | Sprijeda |
| `photos_side` | Side | Sa strane |
| `photos_back` | Back | Straga |
| `photos_front_photo` | Front photo, %1$s | Fotografija sprijeda, %1$s |
| `photos_side_photo` | Side photo, %1$s | Fotografija sa strane, %1$s |
| `photos_back_photo` | Back photo, %1$s | Fotografija straga, %1$s |
| `photos_angle_empty` | No photos from this angle yet. | Još nema fotografija iz ovog kuta. |
| `photos_open` | open the photo | otvori fotografiju |
| `photos_saving` | Saving… | Spremanje… |
| `photos_added` | Photo added | Fotografija dodana |
| `photos_save_failed` | Couldn’t save the photo. Check free storage. | Fotografija nije spremljena. Provjeri ima li slobodne pohrane. |
| `photos_unreadable` | Couldn’t open that photo. Try another one. | Ta se fotografija ne može otvoriti. Pokušaj s drugom. |
| `photos_no_camera` | This phone has no camera app. | Na ovom mobitelu nema aplikacije za kameru. |
| `photos_missing` | Not on this phone | Nije na ovom mobitelu |
| `photos_missing_body` | This photo isn’t on this phone. Photos aren’t part of Google’s backup, so they don’t come back with it. | Ove fotografije nema na ovom mobitelu. Fotografije nisu dio Googleove sigurnosne kopije pa se s njom ne vraćaju. |
| `photos_broken` | Can’t be opened | Ne može se otvoriti |
| `photos_error_title` | Couldn’t load your photos | Fotografije se nisu učitale |
| `photos_error_body` | Peak couldn’t read its list of photos. Try again. | Peak nije mogao pročitati popis fotografija. Pokušaj ponovno. |
| `photos_change_date` | Change the date | Promijeni datum |
| `photos_delete` | Delete photo | Izbriši fotografiju |
| `photos_delete_title` | Delete this photo? | Izbrisati ovu fotografiju? |
| `photos_delete_body` | It’s removed from Peak. This can’t be undone. | Uklanja se iz Peaka. Ovo se ne može poništiti. |
| `photos_delete_failed` | Couldn’t delete the photo. Try again. | Fotografija nije izbrisana. Pokušaj ponovno. |
