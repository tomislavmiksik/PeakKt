# Design: 0056 The day of a new photo

- The picked day is its own saved state (`newDate`, null until picked) next to the side. The camera and the gallery both
  use it. `ProgressPhotoRepository.add` takes it as `date`; null means the day the photo says, else today.
- `ProgressPhotosViewModel` opens the camera and the gallery for New measurement too. A saved flag says which of the two
  the open one is for, so one place owns the camera's file. For the sheet it copies the picture as a draft and hands it
  to `ProgressViewModel` through the screen.
- A draft is a finished copy (no location, right way up) in `no_backup/photo-drafts/`. `progress-photos/` won't do: its
  first read deletes files without an entry, and that happens right after Android brings Peak back. The cache won't do
  either, because Android may empty it. Drafts the sheet doesn't name are deleted on Cancel, on Save and when Progress
  opens.
- Save copies the drafts and adds their entries in one step, then saves the numbers. When either fails nothing of the
  photos is kept, the sheet stays open and the drafts are still there to try again.
- The sheet (day, texts, photos, field) is one JSON string in the saved state. Peak didn't keep it before.
- `Modifier.keepSheetOpenOnScroll()` takes what the content didn't scroll, which Material's sheet would otherwise use to
  move itself. It is on New measurement, Edit profile, Edit goal, the day type, the meal editor and a food's amount.
  Sheets with nothing to lose keep Material's behaviour.
- New measurement's scrolling part now ends above the keyboard, not behind it, so Save is reached whole.
- The places reuse `PhotoPicture`, so a draft is read out as "Front photo, December 24".

| Test ID | What |
|---|---|
| `photos-add-date`, `photos-add-date-value` | the day in Add photo |
| `measurement-photo-front`, `-side`, `-back` | an empty place |
| `measurement-photo-front-picture` | the photo in it |
| `measurement-photo-take`, `-choose`, `-remove` | the place's menu |
| `measurement-photo-error` | why a photo wasn't added |
