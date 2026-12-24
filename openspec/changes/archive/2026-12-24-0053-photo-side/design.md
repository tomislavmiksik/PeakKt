# Design: 0053 Pick a progress photo's side

- The side of the photo being added is its own state, `newAngle`, set to the tab's side when Add photo opens. It is
  saved state and used by the camera and the gallery alike. Before, only the camera's angle was saved separately and
  the gallery used the tab's.
- The tab changes to the photo's side when saving starts, so "Saving…" already shows in the right place.
- `ProgressPhotoRepository.setAngle` writes the entry's `pose`. Moving to the side the photo already has does
  nothing.
- `AngleChips` is reused in both sheets, with its own test IDs in each, because the tab's chips stay on screen behind
  a sheet.

| Test ID | What |
|---|---|
| `empty-state-primary` | Add photo on the empty tab |
| `photos-add-angle-front`, `-side`, `-back` | the side in Add photo |
| `photo-sheet-angle-front`, `-side`, `-back` | the side of the opened photo |
