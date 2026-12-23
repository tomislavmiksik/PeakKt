# Design: 0045 Compare progress photos

- `PhotoCompareRoute(angle)` opens `PhotoCompareScreen` from the Photos tab; the Progress tab stays
  selected. `PhotoCompareViewModel` reads the photos, measurements and units. The angle, the two chosen
  photos and the mode are saved state.
- `PhotoComparison` (plain Kotlin) picks the default pair and works out the three tiles.
- `PhotoSlider` draws both pictures in the same frame and clips the upper one at the handle. Dragging
  anywhere on it, or a tap, moves the handle.
- Without a drag: the slider is one TalkBack element with a range and a set-progress action, so it reads
  as a slider and moves with TalkBack's adjust gesture or Voice Access. Left and right arrow keys move it
  5 % when it has the focus. Its description names both days and the share of the first one, which the
  flow checks, because Maestro doesn't see Compose's state description.
- Both pictures are cropped to the same 3 : 4 frame, as the grid does. (The board's frames are 3 : 5; 3 : 4
  is what phone cameras take, so less is cut off.)

| Test ID | What |
|---|---|
| `photos-compare` | Compare first and latest |
| `compare-mode-0`, `compare-mode-1` | Side by side, Slider |
| `compare-left`, `compare-right` | the pictures side by side |
| `compare-slider` | the slider |
| `compare-weight`, `compare-waist`, `compare-time` | the tiles' values |
| `compare-pick-left`, `compare-pick-right`, `compare-swap` | the date buttons, swap |
| `compare-choice-<id>` | a photo in the sheet |
