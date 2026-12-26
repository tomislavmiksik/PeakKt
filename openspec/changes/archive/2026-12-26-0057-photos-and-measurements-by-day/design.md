# Design: 0057 Photos and measurements of a day together

- `ProgressPhotosViewModel` also reads the measurements and the units. The opened photo's day is worked out from them
  by date; nothing new is stored.
- The histories use the same ViewModel, sheet and messages as the Photos tab (`rememberDayPhotos`), each with an
  instance of its own. So moving, dating and deleting a photo work there too.
- `PhotoTile` of the Photos tab is shared with the opened photo; the values are `StatTile`s.

| Test ID | What |
|---|---|
| `photo-day-weight`, `-body-fat`, `-waist`, `-chest`, `-arms`, `-thighs` | the day's values |
| `photo-day-nothing` | No measurements on this day |
| `photo-day-<id>` | another photo of the day |
| `history-photos-<day>` | a day's photo mark, in both histories |
| `weight-week-<year>-<week>-photos` | a week's mark |
